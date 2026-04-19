package com.krishna.document.parser.media

import com.krishna.document.model.DocumentContent
import com.krishna.document.model.DocumentPage
import com.krishna.document.parser.DocumentHandler
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ImageHandler : DocumentHandler {
    
    override fun canHandle(file: File): Boolean {
        val ext = file.extension.lowercase()
        return ext in listOf("jpg", "jpeg", "png", "gif", "bmp", "webp", "svg", "tiff", "ico")
    }

    override suspend fun readDocument(file: File): Result<DocumentContent> = withContext(Dispatchers.IO) {
        try {
            val metadata = mapOf(
                "File Type" to "Image (${file.extension.uppercase()})",
                "File Size" to "${file.length()} bytes",
                "File Path" to file.absolutePath,
                "Last Modified" to java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss").format(java.util.Date(file.lastModified()))
            )
            
            Result.success(
                DocumentContent(
                    text = "[Image File: ${file.name}]\n\nThis is an image file and cannot be displayed as text.\nOpen with an image viewer to view the contents.",
                    pages = 1,
                    metadata = metadata,
                    isEditable = false
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getPage(file: File, pageNumber: Int): Result<DocumentPage> = withContext(Dispatchers.IO) {
        try {
            if (pageNumber != 1) {
                return@withContext Result.failure(Exception("Image files only have 1 page"))
            }
            
            Result.success(
                DocumentPage(
                    pageNumber = 1,
                    content = "[Image File: ${file.name}]\n\nFile Path: ${file.absolutePath}\nSize: ${file.length()} bytes"
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getAllPages(file: File): Result<List<DocumentPage>> = withContext(Dispatchers.IO) {
        try {
            Result.success(
                listOf(
                    DocumentPage(
                        pageNumber = 1,
                        content = "[Image File: ${file.name}]\n\nFile Path: ${file.absolutePath}\nSize: ${file.length()} bytes"
                    )
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun editDocument(file: File, content: String): Result<File> {
        return Result.failure(Exception("Cannot edit image files"))
    }

    override suspend fun save(file: File, outputPath: String): Result<File> {
        return Result.failure(Exception("Image save not supported in this view"))
    }

    override suspend fun extractText(file: File): Result<String> {
        return Result.success("[Image File - No text content]")
    }
}

class VideoAudioHandler : DocumentHandler {
    
    override fun canHandle(file: File): Boolean {
        val ext = file.extension.lowercase()
        val videoFormats = listOf("mp4", "avi", "mkv", "mov", "flv", "wmv", "webm", "m4v")
        val audioFormats = listOf("mp3", "wav", "flac", "aac", "ogg", "m4a", "aiff", "wma")
        return ext in videoFormats || ext in audioFormats
    }

    override suspend fun readDocument(file: File): Result<DocumentContent> = withContext(Dispatchers.IO) {
        try {
            val isAudio = file.extension.lowercase() in listOf("mp3", "wav", "flac", "aac", "ogg", "m4a", "aiff", "wma")
            val type = if (isAudio) "Audio" else "Video"
            
            val metadata = mapOf(
                "File Type" to "$type (${file.extension.uppercase()})",
                "File Size" to formatFileSize(file.length()),
                "File Path" to file.absolutePath,
                "Last Modified" to java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss").format(java.util.Date(file.lastModified()))
            )
            
            Result.success(
                DocumentContent(
                    text = "[$type File: ${file.name}]\n\nThis is a $type file and cannot be displayed as text.\nOpen with a media player to play the contents.",
                    pages = 1,
                    metadata = metadata,
                    isEditable = false
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getPage(file: File, pageNumber: Int): Result<DocumentPage> = withContext(Dispatchers.IO) {
        try {
            if (pageNumber != 1) {
                return@withContext Result.failure(Exception("Media files only have 1 page"))
            }
            
            Result.success(
                DocumentPage(
                    pageNumber = 1,
                    content = "[${file.extension.uppercase()} File: ${file.name}]\n\nFile Path: ${file.absolutePath}\nSize: ${formatFileSize(file.length())}"
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getAllPages(file: File): Result<List<DocumentPage>> = withContext(Dispatchers.IO) {
        try {
            Result.success(
                listOf(
                    DocumentPage(
                        pageNumber = 1,
                        content = "[${file.extension.uppercase()} File: ${file.name}]\n\nFile Path: ${file.absolutePath}\nSize: ${formatFileSize(file.length())}"
                    )
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun editDocument(file: File, content: String): Result<File> {
        return Result.failure(Exception("Cannot edit media files"))
    }

    override suspend fun save(file: File, outputPath: String): Result<File> {
        return Result.failure(Exception("Media file save not supported in this view"))
    }

    override suspend fun extractText(file: File): Result<String> {
        return Result.success("[Media File - No text content]")
    }
    
    private fun formatFileSize(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "${bytes / 1024} KB"
            bytes < 1024 * 1024 * 1024 -> "${bytes / (1024 * 1024)} MB"
            else -> "${bytes / (1024 * 1024 * 1024)} GB"
        }
    }
}
