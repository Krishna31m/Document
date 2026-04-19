package com.krishna.document.model

import java.io.File
import java.time.LocalDateTime

data class DocumentFile(
    val id: String = "",
    val name: String,
    val path: String,
    val type: DocumentType,
    val size: Long,
    val createdDate: LocalDateTime,
    val modifiedDate: LocalDateTime,
    val file: File
) {
    val extension: String get() = name.substringAfterLast(".", "")
}

enum class DocumentType {
    // Documents
    PDF,
    WORD,
    DOC,
    DOCX,
    RTF,
    TXT,
    ODT,
    EPUB,
    
    // Spreadsheets
    EXCEL,
    XLSX,
    XLS,
    CSV,
    ODS,
    
    // Presentations
    POWERPOINT,
    PPTX,
    PPT,
    ODP,
    
    // Web/Code
    HTML,
    XML,
    JSON,
    MARKDOWN,
    
    // Image
    IMAGE,
    
    // Video
    VIDEO,
    
    // Audio
    AUDIO,
    
    // Archive
    ARCHIVE,
    
    UNKNOWN;

    companion object {
        fun fromExtension(ext: String): DocumentType {
            return when (ext.lowercase()) {
                // Documents
                "pdf" -> PDF
                "doc" -> DOC
                "docx" -> DOCX
                "word" -> WORD
                "rtf" -> RTF
                "txt" -> TXT
                "odt" -> ODT
                "epub" -> EPUB
                
                // Spreadsheets
                "xls" -> XLS
                "xlsx" -> XLSX
                "csv" -> CSV
                "ods" -> ODS
                
                // Presentations
                "ppt" -> PPT
                "pptx" -> PPTX
                "odp" -> ODP
                
                // Web/Code
                "html", "htm" -> HTML
                "xml" -> XML
                "json" -> JSON
                "md", "markdown" -> MARKDOWN
                
                // Images
                "jpg", "jpeg", "png", "gif", "bmp", "webp", "svg", "tiff" -> IMAGE
                
                // Videos
                "mp4", "avi", "mkv", "mov", "flv", "wmv", "webm", "m4v" -> VIDEO
                
                // Audio
                "mp3", "wav", "flac", "aac", "ogg", "m4a", "aiff", "wma" -> AUDIO
                
                // Archives
                "zip", "rar", "7z", "tar", "gz" -> ARCHIVE
                
                else -> UNKNOWN
            }
        }
    }
}

data class DocumentContent(
    val text: String,
    val pages: Int,
    val metadata: Map<String, String> = emptyMap(),
    val isEditable: Boolean = false
)

data class DocumentPage(
    val pageNumber: Int,
    val content: String,
    val imageData: ByteArray? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as DocumentPage

        if (pageNumber != other.pageNumber) return false
        if (content != other.content) return false
        if (imageData != null) {
            if (other.imageData == null) return false
            if (!imageData.contentEquals(other.imageData)) return false
        } else if (other.imageData != null) return false

        return true
    }

    override fun hashCode(): Int {
        var result = pageNumber
        result = 31 * result + content.hashCode()
        result = 31 * result + (imageData?.contentHashCode() ?: 0)
        return result
    }
}
