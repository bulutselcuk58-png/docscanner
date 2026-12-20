package com.example.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val colorHex: String = "#0F766E",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "signatures")
data class SignatureEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val label: String,
    val imagePath: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val categoryKey: String = "OTHER",
    val folderId: Long? = null,
    val watermarkText: String = "",
    val extractedText: String = "",
    val tags: String = "",
    val receiptMerchant: String = "",
    val receiptDate: String = "",
    val receiptVat: String = "",
    val receiptTotal: String = "",
    val receiptCurrency: String = "TL",
    val reminderAt: Long? = null,
    val reminderNote: String = "",
    val isFavorite: Boolean = false,
    val isPinned: Boolean = false,
    val isLocked: Boolean = false,
    val deletedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val tagList: List<String>
        get() = tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
}

@Entity(
    tableName = "pages",
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("documentId")]
)
data class PageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val documentId: Long,
    val pageIndex: Int,
    val originalPath: String,
    val processedPath: String,
    val filterName: String = "AUTO",
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val rotationDegrees: Int = 0,
    val quadTopLeftX: Float = 0.02f,
    val quadTopLeftY: Float = 0.02f,
    val quadTopRightX: Float = 0.98f,
    val quadTopRightY: Float = 0.02f,
    val quadBottomRightX: Float = 0.98f,
    val quadBottomRightY: Float = 0.98f,
    val quadBottomLeftX: Float = 0.02f,
    val quadBottomLeftY: Float = 0.98f,
    val aiDetected: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class DocumentWithPages(
    @Embedded val document: DocumentEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "documentId"
    )
    val pages: List<PageEntity>
) {
    val sortedPages: List<PageEntity>
        get() = pages.sortedBy { it.pageIndex }

    val coverPath: String?
        get() = sortedPages.firstOrNull()?.processedPath
}
