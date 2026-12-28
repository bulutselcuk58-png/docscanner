package com.example.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.core.CrashGuard
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

/**
 * Handles PBKDF2-HMAC-SHA256 PIN hashing with per-user random salt and
 * hardware-backed Android Keystore AES-256-GCM encryption for locked vault files.
 */
object VaultSecurityManager {

    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val VAULT_KEY_ALIAS = "docscanner_vault_aes_key_v1"
    private const val AES_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_IV_LENGTH_BYTES = 12
    private const val GCM_TAG_LENGTH_BITS = 128

    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val PBKDF2_ITERATIONS = 120_000
    private const val PBKDF2_KEY_BITS = 256
    private const val SALT_LENGTH_BYTES = 16

    const val MAX_PIN_ATTEMPTS = 5
    const val LOCKOUT_DURATION_MS = 30_000L

    fun hashPin(pin: String): Pair<String, String> {
        val salt = ByteArray(SALT_LENGTH_BYTES)
        SecureRandom().nextBytes(salt)
        val derived = derivePinHash(pin, salt)
        val hashB64 = Base64.encodeToString(derived, Base64.NO_WRAP)
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        derived.fill(0)
        return hashB64 to saltB64
    }

    fun verifyPin(pin: String, storedHashB64: String, storedSaltB64: String): Boolean {
        if (pin.isBlank() || storedHashB64.isBlank() || storedSaltB64.isBlank()) return false
        return try {
            val salt = Base64.decode(storedSaltB64, Base64.NO_WRAP)
            val expected = Base64.decode(storedHashB64, Base64.NO_WRAP)
            val actual = derivePinHash(pin, salt)
            val match = MessageDigest.isEqual(expected, actual)
            actual.fill(0)
            expected.fill(0)
            match
        } catch (e: Exception) {
            android.util.Log.w("VaultSecurityManager", "PIN verification failed unexpectedly", e)
            false
        }
    }

    private fun derivePinHash(pin: String, salt: ByteArray): ByteArray {
        val chars = pin.toCharArray()
        return try {
            val spec = PBEKeySpec(chars, salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS)
            SecretKeyFactory.getInstance(PBKDF2_ALGORITHM).generateSecret(spec).encoded
        } finally {
            chars.fill('\u0000')
        }
    }

    fun getVaultEncryptedDir(context: Context): File =
        File(context.filesDir, "vault_enc").apply { mkdirs() }

    fun getVaultTempDir(context: Context): File =
        File(context.cacheDir, "vault_tmp").apply { mkdirs() }

    fun isVaultEncryptedPath(context: Context, path: String): Boolean {
        val vaultDir = getVaultEncryptedDir(context).canonicalPath
        val target = File(path).canonicalPath
        return target.startsWith(vaultDir + File.separator) && path.endsWith(".enc")
    }

    /**
     * Encrypts a plaintext image file into filesDir/vault_enc (.enc) using AES-256-GCM.
     * Format: [1-byte ivLen][ivBytes][ciphertext + GCM tag].
     */
    fun encryptFileToVault(context: Context, sourcePath: String): File? {
        val source = File(sourcePath)
        if (!source.exists()) return null
        if (isVaultEncryptedPath(context, sourcePath)) return source

        val cipher = Cipher.getInstance(AES_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateVaultKey())
        val iv = cipher.iv
        val plaintext = FileInputStream(source).use { it.readBytes() }
        val ciphertext = cipher.doFinal(plaintext)
        plaintext.fill(0)

        val dest = File(getVaultEncryptedDir(context), "v_${UUID.randomUUID()}.enc")
        FileOutputStream(dest).use { out ->
            out.write(iv.size)
            out.write(iv)
            out.write(ciphertext)
        }
        return dest
    }

    /**
     * Decrypts a vault .enc file into a destination file (either permanent scansDir or cacheDir/vault_tmp).
     */
    fun decryptVaultFile(sourceEncPath: String, destFile: File, context: Context? = null): File? {
        val source = File(sourceEncPath)
        if (!source.exists()) return null
        return try {
            val raw = FileInputStream(source).use { it.readBytes() }
            if (raw.size <= 1 + GCM_IV_LENGTH_BYTES) return null
            val ivLen = raw[0].toInt() and 0xFF
            if (ivLen <= 0 || ivLen > 16 || raw.size <= 1 + ivLen) return null
            val iv = raw.copyOfRange(1, 1 + ivLen)
            val ciphertext = raw.copyOfRange(1 + ivLen, raw.size)

            val cipher = Cipher.getInstance(AES_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateVaultKey(), GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
            val plaintext = cipher.doFinal(ciphertext)

            destFile.parentFile?.mkdirs()
            FileOutputStream(destFile).use { it.write(plaintext) }
            plaintext.fill(0)
            destFile
        } catch (e: Exception) {
            if (context != null) {
                CrashGuard.recordException(context, "Kasa Dosya Şifre Çözme", e)
            }
            null
        }
    }

    fun resolveReadablePath(context: Context, storedPath: String): String {
        if (!isVaultEncryptedPath(context, storedPath)) return storedPath
        val source = File(storedPath)
        val tempFile = File(getVaultTempDir(context), "${source.nameWithoutExtension}.jpg")
        if (tempFile.exists() && tempFile.length() > 0L) return tempFile.absolutePath
        return decryptVaultFile(storedPath, tempFile, context)?.absolutePath ?: storedPath
    }

    fun wipeVaultTempDir(context: Context) {
        val dir = getVaultTempDir(context)
        if (dir.exists()) {
            dir.listFiles()?.forEach { file ->
                runCatching { file.delete() }
            }
        }
    }

    private fun getOrCreateVaultKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(VAULT_KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            VAULT_KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }
}
