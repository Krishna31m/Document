package com.krishna.document

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.search.SearchBar
import com.google.android.material.search.SearchView
import com.krishna.document.model.DocumentFile
import com.krishna.document.model.DocumentType
import com.krishna.document.ui.adapters.DocumentAdapter
import com.krishna.document.ui.viewmodels.MainViewModel
import com.krishna.document.utils.PermissionManager
import com.krishna.document.utils.SyncManager
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    
    private val viewModel: MainViewModel by viewModels()
    private lateinit var documentAdapter: DocumentAdapter
    private var permissionsGranted = false

    // Permission request launcher
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.values.all { it }
        
        if (allGranted) {
            // All permissions granted - load documents and start sync
            permissionsGranted = true
            viewModel.loadDocuments()
            SyncManager.startPeriodicSync(this)
        } else {
            // Some or all permissions denied
            permissionsGranted = false
            val deniedPermissions = permissions.filter { !it.value }.keys.toList()
            showPermissionDeniedDialog(deniedPermissions)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setupUI()
        setupObservers()
        checkAndRequestPermissions()
    }
    
    override fun onResume() {
        super.onResume()
        // Auto-refresh documents if permission is already granted
        if (PermissionManager.hasFileAccessPermission(this)) {
            permissionsGranted = true
            viewModel.loadDocuments()
            SyncManager.startPeriodicSync(this)
        }
    }
    
    private fun checkAndRequestPermissions() {
        // Check if permissions are already granted
        if (PermissionManager.hasFileAccessPermission(this)) {
            // Permissions already granted - load documents directly
            permissionsGranted = true
            viewModel.loadDocuments()
            SyncManager.startPeriodicSync(this)
        } else {
            // Permissions not granted - request them
            requestStoragePermissions()
        }
    }
    
    private fun requestStoragePermissions() {
        val permissions = PermissionManager.getRequiredPermissions()
        permissionLauncher.launch(permissions)
    }
    
    private fun showPermissionDeniedDialog(deniedPermissions: List<String> = emptyList()) {
        AlertDialog.Builder(this)
            .setTitle("Storage Permission Required")
            .setMessage("This app needs storage permission to scan and display your documents and files.\n\nWithout this permission, the app cannot function properly.")
            .setPositiveButton("Open Settings") { _, _ ->
                val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                intent.data = android.net.Uri.fromParts("package", packageName, null)
                startActivity(intent)
            }
            .setNegativeButton("Exit App") { _, _ ->
                finish()
            }
            .setCancelable(false)
            .show()
    }

    private fun setupUI() {
        // Setup Search
        val searchBar = findViewById<SearchBar>(R.id.searchBar)
        val searchView = findViewById<SearchView>(R.id.searchView)
        
        searchView.setupWithSearchBar(searchBar)
        
        searchView.editText.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.searchDocuments(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })

        searchView.editText.setOnEditorActionListener { textView, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                val query = textView.text.toString()
                viewModel.searchDocuments(query)
                searchView.hide()
                true
            } else {
                false
            }
        }

        // Setup RecyclerView
        val recyclerView = findViewById<RecyclerView>(R.id.documentsRecyclerView)
        documentAdapter = DocumentAdapter(
            onItemClick = { document ->
                val intent = Intent(this, DocumentViewerActivity::class.java).apply {
                    putExtra("document_path", document.path)
                    putExtra("document_type", document.type.name)
                }
                startActivity(intent)
            },
            onMenuClick = { document ->
                showDocumentMenu(document)
            }
        )
        recyclerView.adapter = documentAdapter
        recyclerView.layoutManager = LinearLayoutManager(this)

        // Setup filter buttons
        findViewById<MaterialButton>(R.id.btnAll).setOnClickListener {
            viewModel.loadDocuments()
        }
        
        // Documents
        findViewById<MaterialButton>(R.id.btnPDF).setOnClickListener {
            viewModel.filterDocumentsByType(DocumentType.PDF)
        }
        
        findViewById<MaterialButton>(R.id.btnDoc).setOnClickListener {
            viewModel.filterDocumentsByType(DocumentType.DOC)
        }
        
        findViewById<MaterialButton>(R.id.btnDocx).setOnClickListener {
            viewModel.filterDocumentsByType(DocumentType.DOCX)
        }
        
        findViewById<MaterialButton>(R.id.btnRTF).setOnClickListener {
            viewModel.filterDocumentsByType(DocumentType.RTF)
        }
        
        findViewById<MaterialButton>(R.id.btnTxt).setOnClickListener {
            viewModel.filterDocumentsByType(DocumentType.TXT)
        }
        
        findViewById<MaterialButton>(R.id.btnODT).setOnClickListener {
            viewModel.filterDocumentsByType(DocumentType.ODT)
        }
        
        // Spreadsheets
        findViewById<MaterialButton>(R.id.btnXlsx).setOnClickListener {
            viewModel.filterDocumentsByType(DocumentType.XLSX)
        }
        
        findViewById<MaterialButton>(R.id.btnXls).setOnClickListener {
            viewModel.filterDocumentsByType(DocumentType.XLS)
        }
        
        findViewById<MaterialButton>(R.id.btnCsv).setOnClickListener {
            viewModel.filterDocumentsByType(DocumentType.CSV)
        }
        
        findViewById<MaterialButton>(R.id.btnOds).setOnClickListener {
            viewModel.filterDocumentsByType(DocumentType.ODS)
        }
        
        // Presentations
        findViewById<MaterialButton>(R.id.btnPptx).setOnClickListener {
            viewModel.filterDocumentsByType(DocumentType.PPTX)
        }
        
        findViewById<MaterialButton>(R.id.btnPpt).setOnClickListener {
            viewModel.filterDocumentsByType(DocumentType.PPT)
        }
        
        findViewById<MaterialButton>(R.id.btnOdp).setOnClickListener {
            viewModel.filterDocumentsByType(DocumentType.ODP)
        }
        
        // Web/Code
        findViewById<MaterialButton>(R.id.btnHtml).setOnClickListener {
            viewModel.filterDocumentsByType(DocumentType.HTML)
        }
        
        findViewById<MaterialButton>(R.id.btnXml).setOnClickListener {
            viewModel.filterDocumentsByType(DocumentType.XML)
        }
        
        findViewById<MaterialButton>(R.id.btnJson).setOnClickListener {
            viewModel.filterDocumentsByType(DocumentType.JSON)
        }
        
        // Media
        findViewById<MaterialButton>(R.id.btnImage).setOnClickListener {
            viewModel.filterDocumentsByType(DocumentType.IMAGE)
        }
        
        findViewById<MaterialButton>(R.id.btnVideo).setOnClickListener {
            viewModel.filterDocumentsByType(DocumentType.VIDEO)
        }
        
        findViewById<MaterialButton>(R.id.btnAudio).setOnClickListener {
            viewModel.filterDocumentsByType(DocumentType.AUDIO)
        }
        
        // Archive
        findViewById<MaterialButton>(R.id.btnArchive).setOnClickListener {
            viewModel.filterDocumentsByType(DocumentType.ARCHIVE)
        }

        // Setup FABs
        findViewById<FloatingActionButton>(R.id.fabAddDocument).setOnClickListener {
            openFilePicker()
        }
    }

    private fun setupObservers() {
        lifecycleScope.launch {
            viewModel.documents.collect { documents ->
                documentAdapter.submitList(documents)
                updateEmptyState(documents.isEmpty())
            }
        }

        lifecycleScope.launch {
            viewModel.isLoading.collect { isLoading ->
                findViewById<ProgressBar>(R.id.loadingProgressBar).visibility = 
                    if (isLoading) android.view.View.VISIBLE else android.view.View.GONE
            }
        }

        lifecycleScope.launch {
            viewModel.error.collect { error ->
                if (!error.isNullOrEmpty()) {
                    showError(error)
                    viewModel.clearError()
                }
            }
        }
    }

    private fun openFilePicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/pdf", "application/msword", 
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
        }
        startActivityForResult(intent, REQUEST_CODE_PICK_FILE)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_PICK_FILE && resultCode == RESULT_OK) {
            data?.data?.let { uri ->
                copyFileFromUri(uri)
            }
        }
    }

    private fun copyFileFromUri(uri: Uri) {
        lifecycleScope.launch {
            try {
                val fileName = getFileNameFromUri(uri) ?: "document"
                // Implementation to copy file from URI to app storage
                viewModel.loadDocuments()
            } catch (e: Exception) {
                showError("Failed to copy file: ${e.message}")
            }
        }
    }

    private fun getFileNameFromUri(uri: Uri): String? {
        return contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex("_display_name")
            cursor.moveToFirst()
            cursor.getString(nameIndex)
        }
    }

    private fun showDocumentMenu(document: DocumentFile) {
        val options = arrayOf(
            "View",
            "Rename",
            "Convert to ${if (document.type == DocumentType.PDF) "Word" else "PDF"}",
            "Delete"
        )

        AlertDialog.Builder(this)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        val intent = Intent(this, DocumentViewerActivity::class.java).apply {
                            putExtra("document_path", document.path)
                            putExtra("document_type", document.type.name)
                        }
                        startActivity(intent)
                    }
                    1 -> showRenameDialog(document)
                    2 -> showConvertDialog(document)
                    3 -> {
                        AlertDialog.Builder(this)
                            .setTitle("Delete Document?")
                            .setMessage("This action cannot be undone.")
                            .setPositiveButton("Delete") { _, _ ->
                                viewModel.deleteDocument(document)
                            }
                            .setNegativeButton("Cancel", null)
                            .show()
                    }
                }
            }
            .show()
    }

    private fun showRenameDialog(document: DocumentFile) {
        val input = android.widget.EditText(this).apply {
            setText(document.name)
        }
        
        AlertDialog.Builder(this)
            .setTitle("Rename Document")
            .setView(input)
            .setPositiveButton("Rename") { _, _ ->
                viewModel.renameDocument(document, input.text.toString())
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showConvertDialog(document: DocumentFile) {
        val targetType = if (document.type == DocumentType.PDF) DocumentType.WORD else DocumentType.PDF
        val ext = if (targetType == DocumentType.PDF) ".pdf" else ".docx"
        val outputFileName = document.name.substringBeforeLast(".") + ext

        AlertDialog.Builder(this)
            .setTitle("Convert Document?")
            .setMessage("Convert ${document.name} to $targetType format?")
            .setPositiveButton("Convert") { _, _ ->
                viewModel.convertDocument(document, targetType, outputFileName)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun updateEmptyState(isEmpty: Boolean) {
        val emptyText = findViewById<TextView>(R.id.emptyStateText)
        emptyText.visibility = if (isEmpty) android.view.View.VISIBLE else android.view.View.GONE
    }

    private fun showError(message: String) {
        AlertDialog.Builder(this)
            .setTitle("Error")
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }

    companion object {
        private const val REQUEST_CODE_PICK_FILE = 1001
    }
}
