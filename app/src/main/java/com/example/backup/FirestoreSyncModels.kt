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
    val isCloudLoading: Boolean = false
) {
    val isAuthenticated: Boolean get() = !userId.isNullOrBlank()
}
