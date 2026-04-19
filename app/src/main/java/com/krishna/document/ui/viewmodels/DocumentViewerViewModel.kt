package com.krishna.document.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.krishna.document.model.DocumentContent
import com.krishna.document.model.DocumentFile
import com.krishna.document.model.DocumentPage
import com.krishna.document.parser.DocumentHandler
import com.krishna.document.parser.pdf.PDFHandler
import com.krishna.document.parser.word.WordDocumentHandler
import com.krishna.document.parser.text.TxtHandler
import com.krishna.document.parser.spreadsheet.ExcelHandler
import com.krishna.document.parser.spreadsheet.CsvHandler
import com.krishna.document.parser.presentation.PowerPointHandler
import com.krishna.document.parser.web.HtmlHandler
import com.krishna.document.parser.web.JsonHandler
import com.krishna.document.parser.web.MarkdownHandler
import com.krishna.document.parser.web.XmlHandler
import com.krishna.document.parser.media.ImageHandler
import com.krishna.document.parser.media.VideoAudioHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File

class DocumentViewerViewModel(application: Application) : AndroidViewModel(application) {
    
    private val handlers: List<DocumentHandler> = listOf(
        // Documents
        PDFHandler(),
        WordDocumentHandler(),
        TxtHandler(),
        MarkdownHandler(),
        HtmlHandler(),
        XmlHandler(),
        JsonHandler(),
        
        // Spreadsheets
        ExcelHandler(),
        CsvHandler(),
        
        // Presentations
        PowerPointHandler(),
        
        // Media
        ImageHandler(),
        VideoAudioHandler()
    )

    private val _documentContent = MutableStateFlow<DocumentContent?>(null)
    val documentContent: StateFlow<DocumentContent?> = _documentContent

    private val _currentPage = MutableStateFlow<DocumentPage?>(null)
    val currentPage: StateFlow<DocumentPage?> = _currentPage

    private val _currentPageNumber = MutableStateFlow(1)
    val currentPageNumber: StateFlow<Int> = _currentPageNumber

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val _editingEnabled = MutableStateFlow(false)
    val editingEnabled: StateFlow<Boolean> = _editingEnabled

    private val _editedContent = MutableStateFlow<String>("")
    val editedContent: StateFlow<String> = _editedContent

    private var currentHandler: DocumentHandler? = null
    private var currentFile: File? = null

    fun loadDocument(document: DocumentFile) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                currentHandler = handlers.find { it.canHandle(document.file) }
                
                if (currentHandler == null) {
                    _error.value = "No handler available for this file type"
                    return@launch
                }

                currentHandler?.readDocument(document.file)?.onSuccess { content ->
                    _documentContent.value = content
                    _editingEnabled.value = content.isEditable
                    _editedContent.value = content.text
                    _error.value = null
                    
                    // Load first page
                    loadPage(1)
                }?.onFailure { e ->
                    _error.value = "Failed to load document: ${e.message}"
                }
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loadPage(pageNumber: Int) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val content = _documentContent.value ?: return@launch
                val document = currentHandler ?: return@launch

                // We need the file to load the page
                // This is a simplified version - you'd want to keep a reference to the file
                _currentPageNumber.value = pageNumber
                _error.value = null
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun nextPage() {
        val content = _documentContent.value ?: return
        val nextPage = _currentPageNumber.value + 1
        if (nextPage <= content.pages) {
            loadPage(nextPage)
        }
    }

    fun previousPage() {
        val prevPage = _currentPageNumber.value - 1
        if (prevPage >= 1) {
            loadPage(prevPage)
        }
    }

    fun goToPage(pageNumber: Int) {
        val content = _documentContent.value ?: return
        if (pageNumber in 1..content.pages) {
            loadPage(pageNumber)
        }
    }

    fun updateEditedContent(newContent: String) {
        _editedContent.value = newContent
    }

    fun saveEdits(document: DocumentFile) {
        if (!_editingEnabled.value) {
            _error.value = "This document type doesn't support editing"
            return
        }

        viewModelScope.launch {
            _isLoading.value = true
            try {
                currentHandler?.editDocument(document.file, _editedContent.value)
                    ?.onSuccess {
                        _error.value = "Document saved successfully"
                        loadDocument(document)
                    }
                    ?.onFailure { e ->
                        _error.value = "Failed to save: ${e.message}"
                    }
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun extractText(document: DocumentFile) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                currentHandler?.extractText(document.file)
                    ?.onSuccess { text ->
                        _editedContent.value = text
                    }
                    ?.onFailure { e ->
                        _error.value = "Failed to extract text: ${e.message}"
                    }
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearError() {
        _error.value = null
    }
}
