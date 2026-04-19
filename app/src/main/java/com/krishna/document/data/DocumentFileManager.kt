package com.krishna.document.data

import android.content.Context
import com.krishna.document.model.DocumentFile
import com.krishna.document.model.DocumentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDateTime
import java.time.Instant
import java.time.ZoneId

class DocumentFileManager(private val context: Context) {
    
    private val documentsDir: File
        get() = File(context.getExternalFilesDir(null), "Documents")

    init {
        if (!documentsDir.exists()) {
            documentsDir.mkdirs()
        }
    }

    suspend fun getDocuments(): Result<List<DocumentFile>> = withContext(Dispatchers.IO) {
        try {
            val documents = mutableListOf<DocumentFile>()
            
            documentsDir.listFiles()?.forEach { file ->
                if (file.isFile) {
                    val documentType = DocumentType.fromExtension(file.extension)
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
            
            Result.success(documents.sortedByDescending { it.modifiedDate })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getDocumentsByType(type: DocumentType): Result<List<DocumentFile>> = withContext(Dispatchers.IO) {
        try {
            getDocuments().getOrNull()?.filter { it.type == type }?.let {
                Result.success(it)
            } ?: Result.failure(Exception("Failed to get documents"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getDocument(documentId: String): Result<DocumentFile> = withContext(Dispatchers.IO) {
        try {
            val documents = getDocuments().getOrNull() ?: return@withContext Result.failure(Exception("No documents found"))
            val doc = documents.find { it.id == documentId } ?: return@withContext Result.failure(Exception("Document not found"))
            Result.success(doc)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveDocument(sourceFile: File, fileName: String): Result<DocumentFile> = withContext(Dispatchers.IO) {
        try {
            val destinationFile = File(documentsDir, fileName)
            sourceFile.copyTo(destinationFile, overwrite = false)
            
            val documentType = DocumentType.fromExtension(sourceFile.extension)
            val documentFile = DocumentFile(
                id = destinationFile.absolutePath.hashCode().toString(),
                name = destinationFile.name,
                path = destinationFile.absolutePath,
                type = documentType,
                size = destinationFile.length(),
                createdDate = LocalDateTime.now(),
                modifiedDate = LocalDateTime.now(),
                file = destinationFile
            )
            
            Result.success(documentFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteDocument(documentFile: DocumentFile): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val deleted = File(documentFile.path).delete()
            if (deleted) {
                Result.success(true)
            } else {
                Result.failure(Exception("Failed to delete document"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun renameDocument(documentFile: DocumentFile, newName: String): Result<DocumentFile> = withContext(Dispatchers.IO) {
        try {
            val oldFile = File(documentFile.path)
            val newFile = File(oldFile.parent, newName)
            
            if (oldFile.renameTo(newFile)) {
                val renamedDoc = documentFile.copy(
                    id = newFile.absolutePath.hashCode().toString(),
                    name = newName,
                    path = newFile.absolutePath,
                    file = newFile,
                    modifiedDate = LocalDateTime.now()
                )
                Result.success(renamedDoc)
            } else {
                Result.failure(Exception("Failed to rename document"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun searchDocuments(query: String): Result<List<DocumentFile>> = withContext(Dispatchers.IO) {
        try {
            val allDocuments = getDocuments().getOrNull() ?: emptyList()
            val results = allDocuments.filter { 
                it.name.contains(query, ignoreCase = true)
            }
            Result.success(results)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getDocumentSize(documentFile: DocumentFile): Result<Long> = withContext(Dispatchers.IO) {
        try {
            val size = File(documentFile.path).length()
            Result.success(size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
