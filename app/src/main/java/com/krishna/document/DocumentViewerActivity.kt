package com.krishna.document

import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.webkit.WebView
import android.widget.EditText
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.krishna.document.model.DocumentType
import com.krishna.document.ui.viewmodels.DocumentViewerViewModel
import kotlinx.coroutines.launch
import java.io.File

class DocumentViewerActivity : AppCompatActivity() {

    private val viewModel: DocumentViewerViewModel by viewModels()
    private lateinit var documentPath: String
    private lateinit var documentType: DocumentType

    // Views
    private lateinit var textViewerContainer: View
    private lateinit var contentText: TextView
    private lateinit var imageViewer: ImageView
    private lateinit var webViewer: WebView
    private lateinit var pagesRecyclerView: RecyclerView
    private lateinit var loadingProgressBar: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_document_viewer)

        documentPath = intent.getStringExtra("document_path") ?: return
        val typeString = intent.getStringExtra("document_type") ?: return
        documentType = DocumentType.valueOf(typeString)

        initViews()
        setupUI()
        setupObservers()
        
        loadDocument()
    }

    private fun initViews() {
        textViewerContainer = findViewById(R.id.textViewerContainer)
        contentText = findViewById(R.id.contentText)
        imageViewer = findViewById(R.id.imageViewer)
        webViewer = findViewById(R.id.webViewer)
        pagesRecyclerView = findViewById(R.id.pagesRecyclerView)
        loadingProgressBar = findViewById(R.id.loadingProgressBar)
        
        // Setup WebView
        webViewer.settings.javaScriptEnabled = true
        webViewer.settings.setSupportZoom(true)
        webViewer.settings.builtInZoomControls = true
        webViewer.settings.displayZoomControls = false
    }

    private fun setupUI() {
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbarViewer)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = File(documentPath).name
    }

    private fun loadDocument() {
        val file = File(documentPath)
        val documentFile = com.krishna.document.model.DocumentFile(
            id = documentPath.hashCode().toString(),
            name = file.name,
            path = documentPath,
            type = documentType,
            size = file.length(),
            createdDate = java.time.LocalDateTime.now(),
            modifiedDate = java.time.LocalDateTime.now(),
            file = file
        )
        viewModel.loadDocument(documentFile)
    }

    private fun setupObservers() {
        lifecycleScope.launch {
            viewModel.documentContent.collect { content ->
                content?.let {
                    displayContent()
                }
            }
        }

        lifecycleScope.launch {
            viewModel.isLoading.collect { isLoading ->
                loadingProgressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
            }
        }

        lifecycleScope.launch {
            viewModel.error.collect { error ->
                if (!error.isNullOrEmpty()) {
                    AlertDialog.Builder(this@DocumentViewerActivity)
                        .setTitle("Error")
                        .setMessage(error)
                        .setPositiveButton("OK", null)
                        .show()
                }
            }
        }
    }

    private fun displayContent() {
        // Reset all views
        textViewerContainer.visibility = View.GONE
        imageViewer.visibility = View.GONE
        webViewer.visibility = View.GONE
        pagesRecyclerView.visibility = View.GONE

        val content = viewModel.documentContent.value ?: return

        when (documentType) {
            DocumentType.IMAGE -> {
                imageViewer.visibility = View.VISIBLE
                val bitmap = BitmapFactory.decodeFile(documentPath)
                imageViewer.setImageBitmap(bitmap)
            }
            
            DocumentType.HTML, DocumentType.MARKDOWN -> {
                webViewer.visibility = View.VISIBLE
                if (documentType == DocumentType.MARKDOWN) {
                    // For markdown, we'd ideally convert to HTML first
                    // Simple text for now or load as text if no converter
                    webViewer.loadData(content.text, "text/plain", "UTF-8")
                } else {
                    webViewer.loadUrl("file://$documentPath")
                }
            }
            
            DocumentType.PDF, DocumentType.WORD, DocumentType.DOC, DocumentType.DOCX -> {
                // If we had multi-page data, we'd use pagesRecyclerView
                // For now, using the text view as the base reader
                textViewerContainer.visibility = View.VISIBLE
                contentText.text = content.text
            }
            
            else -> {
                textViewerContainer.visibility = View.VISIBLE
                contentText.text = content.text
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_viewer, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            R.id.action_edit -> {
                showEditDialog()
                true
            }
            R.id.action_extract_text -> {
                val file = File(documentPath)
                val documentFile = com.krishna.document.model.DocumentFile(
                    id = documentPath.hashCode().toString(),
                    name = file.name,
                    path = documentPath,
                    type = documentType,
                    size = file.length(),
                    createdDate = java.time.LocalDateTime.now(),
                    modifiedDate = java.time.LocalDateTime.now(),
                    file = file
                )
                viewModel.extractText(documentFile)
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showEditDialog() {
        if (!viewModel.editingEnabled.value) {
            AlertDialog.Builder(this)
                .setTitle("Edit Not Supported")
                .setMessage("This document type does not support editing in this viewer.")
                .setPositiveButton("OK", null)
                .show()
            return
        }

        val editText = EditText(this).apply {
            setText(viewModel.editedContent.value)
            isFocusable = true
            requestFocus()
        }

        AlertDialog.Builder(this)
            .setTitle("Edit Document")
            .setView(editText)
            .setPositiveButton("Save") { _, _ ->
                viewModel.updateEditedContent(editText.text.toString())
                val file = File(documentPath)
                val documentFile = com.krishna.document.model.DocumentFile(
                    id = documentPath.hashCode().toString(),
                    name = file.name,
                    path = documentPath,
                    type = documentType,
                    size = file.length(),
                    createdDate = java.time.LocalDateTime.now(),
                    modifiedDate = java.time.LocalDateTime.now(),
                    file = file
                )
                viewModel.saveEdits(documentFile)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
