package com.ajit.odishabookslibrary.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class CatalogResponse(
    val version: Int = 1,
    val updatedAt: String = "",
    val announcement: AnnouncementDto = AnnouncementDto(),
    val categories: List<CategoryDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AnnouncementDto(
    val enabled: Boolean = false,
    val title: String = "",
    val url: String = ""
) {
    val isVisible: Boolean
        get() = enabled && title.isNotBlank()
}

@JsonClass(generateAdapter = true)
data class AnnouncementsFeedDto(
    val items: List<UpdateItemDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class UpdateItemDto(
    val id: String = "",
    val title: String = "",
    val message: String = "",
    val date: String = "",
    val url: String = ""
)

@JsonClass(generateAdapter = true)
data class CategoryDto(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val iconKey: String = "folder",
    val classes: List<ClassDto> = emptyList(),
    val items: List<BookDto> = emptyList()
) {
    val childCount: Int
        get() = if (classes.isNotEmpty()) classes.size else items.size

    val childUnitLabel: String
        get() = if (classes.isNotEmpty()) {
            if (classes.size == 1) "class" else "classes"
        } else {
            if (items.size == 1) "PDF" else "PDFs"
        }
}

@JsonClass(generateAdapter = true)
data class ClassDto(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val subjects: List<SubjectDto> = emptyList(),
    val items: List<BookDto> = emptyList()
) {
    val childCount: Int
        get() = if (subjects.isNotEmpty()) subjects.size else items.size
}

@JsonClass(generateAdapter = true)
data class SubjectDto(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val items: List<BookDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class BookDto(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val sizeBytes: Long = 0L,
    val sha256: String = "",
    val pdfUrl: String = ""
)

sealed interface DownloadState {
    data object Idle : DownloadState
    data class Downloading(val progress: Float?, val bytesRead: Long, val totalBytes: Long) : DownloadState
    data class Failed(val message: String) : DownloadState
}

sealed interface SearchHit {
    val key: String

    data class CategoryHit(val category: CategoryDto) : SearchHit {
        override val key: String = "cat_${category.id}"
    }

    data class ClassHit(val categoryId: String, val categoryTitle: String, val classItem: ClassDto) : SearchHit {
        override val key: String = "cls_${categoryId}_${classItem.id}"
    }

    data class SubjectHit(
        val categoryId: String,
        val classId: String,
        val classTitle: String,
        val subject: SubjectDto
    ) : SearchHit {
        override val key: String = "sub_${categoryId}_${classId}_${subject.id}"
    }

    data class BookHit(val parentLabel: String, val book: BookDto) : SearchHit {
        override val key: String = "bk_${book.id}"
    }
}
