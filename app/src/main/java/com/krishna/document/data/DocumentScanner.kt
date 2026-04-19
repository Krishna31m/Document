package com.krishna.document.data

import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.database.getIntOrNull
import androidx.core.database.getLongOrNull
import androidx.core.database.getStringOrNull
import com.krishna.document.model.DocumentFile
import com.krishna.document.model.DocumentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.ZoneId

class DocumentScanner(private val context: Context) {
    
    private val supportedExtensions = listOf(
        // Documents
        "pdf", "doc", "docx", "txt", "rtf", "odt", "pages", "epub",
        // Spreadsheets
        "xls", "xlsx", "csv", "ods", "numbers",
        // Presentations
        "ppt", "pptx", "odp", "key",
        // Archives
        "zip", "rar", "7z", "tar", "gz",
        // Images
        "jpg", "jpeg", "png", "gif", "bmp", "webp", "svg", "tiff",
        // Videos
        "mp4", "avi", "mkv", "mov", "flv", "wmv", "webm", "m4v",
        // Audio
        "mp3", "wav", "flac", "aac", "ogg", "m4a", "aiff", "wma",
        // Code & Web
        "java", "kt", "py", "js", "ts", "html", "htm", "css", "xml", "json", "sql", "md", "markdown"
    )
    
    companion object {
        // Common document directories
        private fun getDocumentDirectories(): List<File> {
            val dirs = mutableListOf<File>()
            
            // Get external storage directory
            val externalStorageState = Environment.getExternalStorageState()
            if (externalStorageState == Environment.MEDIA_MOUNTED) {
                val externalDir = Environment.getExternalStorageDirectory()
                
                // Add common document directories
                dirs.apply {
                    add(File(externalDir, "Documents"))
                    add(File(externalDir, "Downloads"))
                    add(File(externalDir, "DCIM"))
                    add(File(externalDir, "Pictures"))
                    add(File(externalDir, "Movies"))
                    add(File(externalDir, "Music"))
                    
                    // Some devices have different naming
                    add(File(externalDir, "MyDocuments"))
                    add(File(externalDir, "Docs"))
                }
            }
            
            return dirs.filter { it.exists() && it.isDirectory }
        }
    }
    
    /**
     * Scan all documents from device storage using file system approach
     */
    suspend fun scanAllDocuments(): Result<List<DocumentFile>> = withContext(Dispatchers.IO) {
        try {
            val documents = mutableListOf<DocumentFile>()
            val processedPaths = mutableSetOf<String>() // Prevent duplicates
            
            // Scan common directories
            val dirsToScan = getDocumentDirectories()
            
            for (directory in dirsToScan) {
                scanDirectory(directory, documents, processedPaths, maxDepth = 1)
            }
            
            // Sort by modified date
            Result.success(
                documents
                    .distinctBy { it.path }
                    .sortedByDescending { it.modifiedDate }
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * Scan documents using MediaStore (recommended for Android 10+)
     */
    suspend fun scanDocumentsUsingMediaStore(): Result<List<DocumentFile>> = withContext(Dispatchers.IO) {
        try {
            val documents = mutableListOf<DocumentFile>()
            
            // Query all files from MediaStore
            val projection = arrayOf(
                MediaStore.Files.FileColumns._ID,
                MediaStore.Files.FileColumns.DISPLAY_NAME,
                MediaStore.Files.FileColumns.DATA,
                MediaStore.Files.FileColumns.SIZE,
                MediaStore.Files.FileColumns.DATE_MODIFIED,
                MediaStore.Files.FileColumns.MIME_TYPE
            )
            
            val contentResolver = context.contentResolver
            val cursor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentResolver.query(
                    MediaStore.Files.getContentUri("external"),
                    projection,
                    null,
                    null,
                    "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"
                )
            } else {
                null
            }
            
            cursor?.use {
                val displayNameColumn = it.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
                val dataColumn = it.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATA)
                val sizeColumn = it.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
                val dateModifiedColumn = it.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_MODIFIED)
                
                while (it.moveToNext()) {
                    val displayName = it.getStringOrNull(displayNameColumn) ?: continue
                    val path = it.getStringOrNull(dataColumn) ?: continue
                    val size = it.getLongOrNull(sizeColumn) ?: 0L
                    val dateModified = it.getLongOrNull(dateModifiedColumn) ?: 0L
                    
                    val file = File(path)
                    if (file.exists() && file.isFile) {
                        val extension = displayName.substringAfterLast(".", "").lowercase()
                        
                        if (supportedExtensions.contains(extension)) {
                            val documentType = DocumentType.fromExtension(extension)
                            if (documentType != DocumentType.UNKNOWN) {
                                val docFile = DocumentFile(
                                    id = path.hashCode().toString(),
                                    name = displayName,
                                    path = path,
                                    type = documentType,
                                    size = size,
                                    createdDate = Instant.ofEpochSecond(dateModified)
                                        .atZone(ZoneId.systemDefault()).toLocalDateTime(),
                                    modifiedDate = Instant.ofEpochSecond(dateModified)
                                        .atZone(ZoneId.systemDefault()).toLocalDateTime(),
                                    file = file
                                )
                                documents.add(docFile)
                            }
                        }
                    }
                }
            }
            
            Result.success(documents.distinctBy { it.path })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * Recursively scan directory for documents
     */
    private fun scanDirectory(
        directory: File,
        documents: MutableList<DocumentFile>,
        processedPaths: MutableSet<String>,
        maxDepth: Int = 3,
        currentDepth: Int = 0
    ) {
        if (currentDepth >= maxDepth || !directory.isDirectory) return
        
        try {
            directory.listFiles()?.forEach { file ->
                val absolutePath = file.absolutePath
                
                // Skip if already processed
                if (absolutePath in processedPaths) return@forEach
                processedPaths.add(absolutePath)
                
                when {
                    file.isFile -> {
                        val extension = file.extension.lowercase()
                        if (supportedExtensions.contains(extension)) {
                            val documentType = DocumentType.fromExtension(extension)
                            if (documentType != DocumentType.UNKNOWN) {
                                documents.add(
                                    DocumentFile(
                                        id = absolutePath.hashCode().toString(),
                                        name = file.name,
                                        path = absolutePath,
                                        type = documentType,
                                        size = file.length(),
                                        createdDate = Instant.ofEpochMilli(file.lastModified())
                                            .atZone(ZoneId.systemDefault()).toLocalDateTime(),
                                        modifiedDate = Instant.ofEpochMilli(file.lastModified())
                                            .atZone(ZoneId.systemDefault()).toLocalDateTime(),
                                        file = file
                                    )
                                )
                            }
                        }
                    }
                    file.isDirectory && currentDepth < maxDepth - 1 -> {
                        // Only recurse for certain directories
                        val dirName = file.name.lowercase()
                        if (!dirName.startsWith(".") && 
                            dirName !in listOf("android", "cache", "com", "data", "system")) {
                            scanDirectory(file, documents, processedPaths, maxDepth, currentDepth + 1)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            // Silently handle permission errors on specific directories
        }
    }
    
    /**
     * Get all files from a specific directory
     */
    suspend fun getFilesFromDirectory(dirPath: String): Result<List<DocumentFile>> = withContext(Dispatchers.IO) {
        try {
            val documents = mutableListOf<DocumentFile>()
            val directory = File(dirPath)
            
            if (!directory.exists() || !directory.isDirectory) {
                return@withContext Result.failure(Exception("Directory not found"))
            }
            
            directory.listFiles()?.forEach { file ->
                if (file.isFile) {
                    val extension = file.extension.lowercase()
                    if (supportedExtensions.contains(extension)) {
                        val documentType = DocumentType.fromExtension(extension)
                        if (documentType != DocumentType.UNKNOWN) {
                            documents.add(
                                DocumentFile(
                                    id = file.absolutePath.hashCode().toString(),
                                    name = file.name,
                                    path = file.absolutePath,
                                    type = documentType,
                                    size = file.length(),
                                    createdDate = Instant.ofEpochMilli(file.lastModified())
                                        .atZone(ZoneId.systemDefault()).toLocalDateTime(),
                                    modifiedDate = Instant.ofEpochMilli(file.lastModified())
                                        .atZone(ZoneId.systemDefault()).toLocalDateTime(),
                                    file = file
                                )
                            )
                        }
                    }
                }
            }
            
            Result.success(documents.sortedByDescending { it.modifiedDate })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
