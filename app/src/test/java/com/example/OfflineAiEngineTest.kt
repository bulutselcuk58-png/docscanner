package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.NetworkConnectivityMonitor
import com.example.scanner.ClassifiedDocumentKind
import com.example.scanner.DocumentCategory
import com.example.scanner.OfflineAiEngine
import com.example.scanner.OfflineAiJob
import com.example.scanner.OfflineAiJobQueue
import com.example.scanner.OfflineAiJobStatus
import com.example.scanner.OfflineAiJobType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.SocketTimeoutException
import java.net.UnknownHostException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OfflineAiEngineTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        OfflineAiJobQueue.clearAll(context)
    }

    @Test
    fun extractEntities_findsTurkishDatesAmountsIbanEmailPhoneAndTaxId() {
        val sample = """
            Fatura Tarihi: 14.03.2027
            VKN: 1234567890
            İletişim: muhasebe@ornekfirma.com.tr | 0532 123 45 67
            IBAN: TR12 0006 1005 1978 6457 8413 26
            Genel Toplam: 4.250,75 TL
        """.trimIndent()

        val result = OfflineAiEngine.extractEntities(sample)

        assertTrue(result.dates.contains("14.03.2027"))
        assertTrue(result.amounts.contains("4.250,75 TL"))
        assertEquals(1, result.ibans.size)
        assertTrue(result.ibans.first().startsWith("TR12 0006"))
        assertTrue(result.emails.contains("muhasebe@ornekfirma.com.tr"))
        assertTrue(result.phones.any { it.contains("0532") })
        assertTrue(result.taxOrIdNumbers.contains("1234567890"))
    }

    @Test
    fun summarizeText_extractsPrimaryAmountDateAndKeyPoints() {
        val sample = """
            Sayın Müşteri,
            Şubat 2027 elektrik faturanız oluşturulmuştur.
            Son ödeme tarihi 25.02.2027 olarak belirlenmiştir.
            KDV dahil genel toplam tutar 1.840,50 TL'dir.
            Ödemenizi zamanında yapmanız halinde gecikme bedeli uygulanmaz.
        """.trimIndent()

        val summary = OfflineAiEngine.summarizeText("Elektrik Faturası", sample)

        assertTrue(summary.title.contains("Çevrimdışı"))
        assertEquals("25.02.2027", summary.detectedDate)
        assertEquals("1.840,50 TL", summary.detectedAmount)
        assertTrue(summary.keyPoints.isNotEmpty())
        assertTrue(summary.summary.contains("1.840,50 TL"))
    }

    @Test
    fun classifyText_distinguishesReceiptContractIdAndNotes() {
        val receipt = OfflineAiEngine.classifyText("Kasa fişi KDV %10 toplam 245,00 TL kredi kartı POS satış fişi market")
        assertEquals(ClassifiedDocumentKind.RECEIPT, receipt.documentKind)
        assertEquals(DocumentCategory.INVOICE, receipt.category)
        assertTrue(receipt.tags.contains("fiş"))

        val contract = OfflineAiEngine.classifyText("Kira Sözleşmesi madde 1 taraflar kiracı kiraya veren fesih depozito imza")
        assertEquals(ClassifiedDocumentKind.CONTRACT, contract.documentKind)
        assertEquals(DocumentCategory.CONTRACT, contract.category)

        val idCard = OfflineAiEngine.classifyText("T.C. Kimlik Kartı anne adı baba adı doğum tarihi")
        assertEquals(ClassifiedDocumentKind.ID_CARD, idCard.documentKind)
        assertEquals(DocumentCategory.ID, idCard.category)

        val notes = OfflineAiEngine.classifyText("Haftalık toplantı tutanak gündem kararlar katılımcılar aksiyon listesi")
        assertEquals(ClassifiedDocumentKind.NOTES, notes.documentKind)
        assertEquals(DocumentCategory.NOTES, notes.category)
    }

    @Test
    fun answerQuestion_returnsEntitiesAndMatchingTurkishSentences() {
        val text = """
            Kira sözleşmesi 01.05.2027 tarihinde başlar.
            Aylık kira tutarı 24.500,00 TL olarak ödenir.
            Ödemeler TR12 0006 1005 1978 6457 8413 26 hesabına yapılır.
            Tahliye için en az 30 gün önceden yazılı bildirim gerekir.
        """.trimIndent()

        val amountAns = OfflineAiEngine.answerQuestion(text, "Toplam tutar ne kadar?")
        assertTrue(amountAns.contains("24.500,00 TL"))

        val dateAns = OfflineAiEngine.answerQuestion(text, "Tarih ne zaman?")
        assertTrue(dateAns.contains("01.05.2027"))

        val ibanAns = OfflineAiEngine.answerQuestion(text, "IBAN numarası nedir?")
        assertTrue(ibanAns.contains("TR12 0006"))

        val noticeAns = OfflineAiEngine.answerQuestion(text, "Tahliye bildirimi kaç gün?")
        assertTrue(noticeAns.contains("30 gün"))
    }

    @Test
    fun offlineAiJobQueue_serializesDedupesAndUpdatesStatus() {
        val first = OfflineAiJobQueue.enqueue(context, 42L, "Kira Sözleşmesi", OfflineAiJobType.SUMMARY)
        val duplicate = OfflineAiJobQueue.enqueue(context, 42L, "Kira Sözleşmesi", OfflineAiJobType.SUMMARY)
        assertEquals(first.id, duplicate.id)
        assertEquals(1, OfflineAiJobQueue.pendingCount(context))

        val second = OfflineAiJobQueue.enqueue(context, 99L, "Fatura", OfflineAiJobType.CLASSIFICATION)
        assertEquals(2, OfflineAiJobQueue.pendingCount(context))

        OfflineAiJobQueue.updateStatus(context, first.id, OfflineAiJobStatus.COMPLETED)
        OfflineAiJobQueue.clearCompletedAndFailed(context)
        assertEquals(1, OfflineAiJobQueue.pendingCount(context))

        val serialized = OfflineAiJobQueue.serialize(listOf(second, OfflineAiJob(id = "invalid", documentId = -1L, documentTitle = "Bad", jobType = OfflineAiJobType.SUMMARY)))
        val restored = OfflineAiJobQueue.deserialize(serialized)
        assertEquals(1, restored.size)
        assertEquals(99L, restored.first().documentId)
        assertEquals(OfflineAiJobType.CLASSIFICATION, restored.first().jobType)
    }

    @Test
    fun isOfflineFailure_detectsNetworkErrorsOnly() {
        assertTrue(NetworkConnectivityMonitor.isOfflineFailure(UnknownHostException("Unable to resolve host")))
        assertTrue(NetworkConnectivityMonitor.isOfflineFailure(SocketTimeoutException("timeout")))
        assertTrue(NetworkConnectivityMonitor.isOfflineFailure(RuntimeException("Service UNAVAILABLE")))
        assertFalse(NetworkConnectivityMonitor.isOfflineFailure(IllegalArgumentException("Bad bitmap dimensions")))
        assertFalse(NetworkConnectivityMonitor.isOfflineFailure(null))
    }
}
