package com.krishna.document.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.krishna.document.converter.DocumentConverter
import com.krishna.document.data.DocumentFileManager
import com.krishna.document.data.DocumentScanner
import com.krishna.document.model.DocumentFile
import com.krishna.document.model.DocumentType
import com.krishna.document.parser.DocumentHandler
import com.krishna.document.parser.pdf.PDFHandler
import com.krishna.document.parser.word.WordDocumentHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val fileManager = DocumentFileManager(application)
    private val documentScanner = DocumentScanner(application)
    private val converter = DocumentConverter()
    
    private val handlers: List<DocumentHandler> = listOf(
        PDFHandler(),
        WordDocumentHandler()
    )

    private val _documents = MutableStateFlow<List<DocumentFile>>(emptyList())
    val documents: StateFlow<List<DocumentFile>> = _documents

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val _selectedDocument = MutableStateFlow<DocumentFile?>(null)
    val selectedDocument: StateFlow<DocumentFile?> = _selectedDocument

    /**
     * Load all documents from device storage (scans all files)
     * First tries using MediaStore (Android 10+), then falls back to file system scanning
     */
    fun loadDocuments() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                // Try using MediaStore first (more efficient on Android 10+)
                val result = documentScanner.scanDocumentsUsingMediaStore()
                
                // If MediaStore returns empty or fails, use file system scanning
                val documents = result.getOrNull() ?: emptyList()
                
                if (documents.isEmpty()) {
                    // Fallback to file system scanning
                    val fallbackResult = documentScanner.scanAllDocuments()
                    fallbackResult.onSuccess { docs ->
                        _documents.value = docs
                        _error.value = null
                    }.onFailure { e ->
                        _error.value = "Failed to scan documents: ${e.message}"
                    }
                } else {
                    _documents.value = documents
                    _error.value = null
                }
            } catch (e: Exception) {
                // Final fallback to app's document directory
                try {
                    val result = fileManager.getDocuments()
                    result.onSuccess { docs ->
                        _documents.value = docs
                        _error.value = null
                    }.onFailure { e2 ->
                        _error.value = "Error: ${e.message ?: e2.message}"
                    }
                } catch (e2: Exception) {
                    _error.value = "Failed to load documents: ${e.message}"
                }
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Background sync - loads documents without showing loading indicator
     * Called by periodic sync worker
     */
    fun syncDocumentsInBackground() {
        viewModelScope.launch {
            try {
                // Try using MediaStore first (more efficient on Android 10+)
                val result = documentScanner.scanDocumentsUsingMediaStore()
                
                // If MediaStore returns empty or fails, use file system scanning
                val documents = result.getOrNull() ?: emptyList()
                
                if (documents.isEmpty()) {
                    // Fallback to file system scanning
                    val fallbackResult = documentScanner.scanAllDocuments()
                    fallbackResult.onSuccess { docs ->
                        _documents.value = docs
                    }
                } else {
                    _documents.value = documents
                }
            } catch (e: Exception) {
                // Silently fail during background sync
                android.util.Log.d("MainViewModel", "Background sync error: ${e.message}")
            }
        }
    }

    fun filterDocumentsByType(type: DocumentType) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                // Scan all documents first
                val result = documentScanner.scanDocumentsUsingMediaStore()
                val allDocuments = result.getOrNull() ?: let {
                    // Fallback to file system scanning
                    documentScanner.scanAllDocuments().getOrNull() ?: emptyList()
                }
                
                // Filter by type
                val filteredDocuments = allDocuments.filter { it.type == type }
                _documents.value = filteredDocuments
                _error.value = null
            } catch (e: Exception) {
                _error.value = "Filter failed: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun searchDocuments(query: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = fileManager.searchDocuments(query)
                result.onSuccess { docs ->
                    _documents.value = docs
                    _error.value = null
                }.onFailure { e ->
                    _error.value = e.message
                }
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun selectDocument(document: DocumentFile) {
        _selectedDocument.value = document
    }

    fun deleteDocument(document: DocumentFile) {
        viewModelScope.launch {
            try {
                fileManager.deleteDocument(document).onSuccess {
                    loadDocuments()
                    _selectedDocument.value = null
                }.onFailure { e ->
                    _error.value = "Delete failed: ${e.message}"
                }
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }

    fun renameDocument(document: DocumentFile, newName: String) {
        viewModelScope.launch {
            try {
                fileManager.renameDocument(document, newName).onSuccess {
                    loadDocuments()
                    _selectedDocument.value = it
                }.onFailure { e ->
                    _error.value = "Rename failed: ${e.message}"
                }
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }

    fun convertDocument(
        sourceDocument: DocumentFile,
        targetType: DocumentType,
        outputFileName: String
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val outputPath = File(
                    sourceDocument.file.parent,
                    outputFileName
                ).absolutePath
                
                converter.convertDocument(sourceDocument, targetType, outputPath).onSuccess {
                    _error.value = "Conversion successful!"
                    loadDocuments()
                }.onFailure { e ->
                    _error.value = "Conversion failed: ${e.message}"
                }
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearError() {
        _error.value = null
    }

    fun getHandlerForFile(file: File): DocumentHandler? {
        return handlers.find { it.canHandle(file) }
    }
}
