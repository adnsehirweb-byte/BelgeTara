package com.belgetara.app.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

enum class ImageFilterType(val labelTr: String) {
    ORIGINAL("Orijinal"),
    BW("Siyah-Beyaz"),
    GRAYSCALE("Gri Tonlama"),
    ENHANCED("Renkli İyileştirme")
}

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val folderName: String = "Genel",
    val tagsCsv: String = "",
    val isFavorite: Boolean = false,
    val isTrashed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val extractedText: String = ""
)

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
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val documentId: Long,
    val orderIndex: Int,
    val originalPath: String,
    val processedPath: String,
    val filterType: ImageFilterType = ImageFilterType.ORIGINAL,
    val rotationDegrees: Int = 0
)

data class DocumentWithPages(
    @Embedded val document: DocumentEntity,
    @Relation(parentColumn = "id", entityColumn = "documentId")
    val pages: List<PageEntity>
) {
    val sortedPages: List<PageEntity>
        get() = pages.sortedBy { it.orderIndex }
}
