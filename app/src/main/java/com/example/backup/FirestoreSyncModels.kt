package com.example.backup

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudFolder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val colorHex: String = "#0F766E",
    val clientCreatedAt: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudDocument(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val categoryKey: String = "OTHER",
    val folderSyncId: String? = null,
    val watermarkText: String = "",
    val extractedText: String = "",
    val tags: List<String> = emptyList(),
    val receiptMerchant: String = "",
    val receiptDate: String = "",
    val receiptVat: String = "",
    val receiptTotal: String = "",
    val receiptCurrency: String = "TL",
    val reminderAt: Long? = null,
    val reminderNote: String = "",
    val favorite: Boolean = false,
    val pinned: Boolean = false,
    val locked: Boolean = false,
    val pageCount: Long = 0L,
    val deletedAt: Long? = null,
    val clientCreatedAt: Long = 0L,
    val clientUpdatedAt: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudPage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val docSyncId: String = "",
    val pageIndex: Long = 0L,
    val filterName: String = "AUTO",
    val brightness: Double = 0.0,
    val contrast: Double = 1.0,
    val rotationDegrees: Long = 0L,
    val quadTopLeftX: Double = 0.02,
    val quadTopLeftY: Double = 0.02,
    val quadTopRightX: Double = 0.98,
    val quadTopRightY: Double = 0.02,
    val quadBottomRightX: Double = 0.98,
    val quadBottomRightY: Double = 0.98,
    val quadBottomLeftX: Double = 0.02,
    val quadBottomLeftY: Double = 0.98,
    val aiDetected: Boolean = false,
    val imageBase64: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CloudSyncUploadReport(
    val syncedFolders: Int,
    val syncedDocuments: Int,
    val syncedPages: Int,
    val skippedLockedImages: Int
)

data class CloudSyncRestoreReport(
    val restoredFolders: Int,
    val restoredDocuments: Int,
    val updatedDocuments: Int,
    val restoredPages: Int
)

data class FirestoreSyncUiState(
    val userId: String? = null,
    val userEmail: String = "",
    val userDisplayName: String = "",
    val isSigningIn: Boolean = false,
    val isSyncing: Boolean = false,
    val syncStatusText: String = "",
    val lastResultText: String = "",
    val errorMessage: String? = null,
    val cloudDocuments: List<CloudDocument> = emptyList(),
    val cloudFolders: List<CloudFolder> = emptyList(),
    val isCloudLoading: Boolean = false,
    val isCloudAvailable: Boolean = true
) {
    val isAuthenticated: Boolean get() = !userId.isNullOrBlank()
}

data class LocalSyncSnapshot(
    val localId: Long,
    val title: String,
    val pageCount: Int,
    val tags: List<String>,
    val extractedText: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isLocked: Boolean
)

data class CloudSyncConflict(
    val cloudDoc: CloudDocument,
    val localSnapshot: LocalSyncSnapshot,
    val reasons: List<String>
)

private const val CONFLICT_TIMESTAMP_TOLERANCE_MS = 2_000L

/**
 * Matches cloud documents against local snapshots using syncMap (localId -> cloudId)
 * with a fallback match on createdAt + title, and reports meaningful divergences.
 */
fun detectCloudSyncConflicts(
    cloudDocs: List<CloudDocument>,
    localSnapshots: List<LocalSyncSnapshot>,
    localToCloudIdMap: Map<Long, String>
): Map<String, CloudSyncConflict> {
    if (cloudDocs.isEmpty() || localSnapshots.isEmpty()) return emptyMap()
    val localByCloudId = mutableMapOf<String, LocalSyncSnapshot>()
    for (local in localSnapshots) {
        val mappedCloudId = localToCloudIdMap[local.localId]
        if (!mappedCloudId.isNullOrBlank()) {
            localByCloudId[mappedCloudId] = local
        }
    }

    val conflicts = linkedMapOf<String, CloudSyncConflict>()
    for (cloud in cloudDocs) {
        if (cloud.deletedAt != null) continue
        val local = localByCloudId[cloud.id]
            ?: localSnapshots.firstOrNull {
                it.createdAt > 0L && it.createdAt == cloud.clientCreatedAt && it.title == cloud.title
            }
            ?: continue

        val reasons = mutableListOf<String>()
        val cleanLocalTitle = local.title.trim()
        val cleanCloudTitle = cloud.title.trim()
        if (cleanLocalTitle != cleanCloudTitle) {
            reasons += "Başlık farklı"
        }
        if (local.pageCount.toLong() != cloud.pageCount) {
            reasons += "Sayfa sayısı farklı (${local.pageCount} ↔ ${cloud.pageCount})"
        }
        val localTagSet = local.tags.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
        val cloudTagSet = cloud.tags.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
        if (localTagSet != cloudTagSet) {
            reasons += "Etiketler farklı"
        }
        val localOcr = local.extractedText.trim()
        val cloudOcr = cloud.extractedText.trim()
        if (localOcr != cloudOcr) {
            reasons += "OCR metni farklı"
        }
        val cloudUpdatedMs = cloud.clientUpdatedAt.takeIf { it > 0L }
            ?: cloud.updatedAt?.toDate()?.time
            ?: 0L
        if (reasons.isEmpty() && local.updatedAt > 0L && cloudUpdatedMs > 0L &&
            kotlin.math.abs(local.updatedAt - cloudUpdatedMs) > CONFLICT_TIMESTAMP_TOLERANCE_MS
        ) {
            reasons += "Güncelleme zamanı farklı"
        }

        if (reasons.isNotEmpty()) {
            conflicts[cloud.id] = CloudSyncConflict(
                cloudDoc = cloud,
                localSnapshot = local,
                reasons = reasons
            )
        }
    }
    return conflicts
}

