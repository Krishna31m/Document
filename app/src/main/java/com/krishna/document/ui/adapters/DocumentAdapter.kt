package com.krishna.document.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.krishna.document.R
import com.krishna.document.model.DocumentFile
import com.krishna.document.model.DocumentType
import com.krishna.document.utils.FileUtils
import java.time.format.DateTimeFormatter

class DocumentAdapter(
    private val onItemClick: (DocumentFile) -> Unit,
    private val onMenuClick: (DocumentFile) -> Unit
) : ListAdapter<DocumentFile, DocumentAdapter.DocumentViewHolder>(DocumentDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DocumentViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_document, parent, false)
        return DocumentViewHolder(view, onItemClick, onMenuClick)
    }

    override fun onBindViewHolder(holder: DocumentViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class DocumentViewHolder(
        itemView: android.view.View,
        private val onItemClick: (DocumentFile) -> Unit,
        private val onMenuClick: (DocumentFile) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {

        private lateinit var currentDocument: DocumentFile
        private val documentName: android.widget.TextView = itemView.findViewById(R.id.documentName)
        private val documentInfo: android.widget.TextView = itemView.findViewById(R.id.documentInfo)
        private val documentDate: android.widget.TextView = itemView.findViewById(R.id.documentDate)
        private val documentIcon: android.widget.ImageView = itemView.findViewById(R.id.documentIcon)
        private val documentMenu: android.widget.ImageButton = itemView.findViewById(R.id.documentMenu)

        init {
            itemView.setOnClickListener {
                onItemClick(currentDocument)
            }
            documentMenu.setOnClickListener {
                onMenuClick(currentDocument)
            }
        }

        fun bind(document: DocumentFile) {
            currentDocument = document

            // Set document name
            documentName.text = document.name

            // Set document icon based on type
            val iconRes = when (document.type) {
                DocumentType.PDF -> R.drawable.ic_file_pdf
                DocumentType.DOC, DocumentType.DOCX, DocumentType.WORD -> R.drawable.ic_file_word
                DocumentType.XLS, DocumentType.XLSX, DocumentType.EXCEL, DocumentType.CSV -> R.drawable.ic_file_excel
                DocumentType.PPT, DocumentType.PPTX, DocumentType.POWERPOINT -> R.drawable.ic_file_ppt
                DocumentType.TXT, DocumentType.RTF, DocumentType.MARKDOWN -> R.drawable.ic_file_text
                DocumentType.IMAGE -> android.R.drawable.ic_menu_gallery
                DocumentType.VIDEO -> android.R.drawable.ic_media_play
                DocumentType.AUDIO -> android.R.drawable.ic_media_play // Ideally an audio icon
                else -> android.R.drawable.ic_menu_edit
            }
            documentIcon.setImageResource(iconRes)
            
            // Remove tint to show the original colors from vector drawable
            documentIcon.imageTintList = null

            // Set document info
            val typeLabel = document.type.name
            documentInfo.text = "$typeLabel • ${FileUtils.formatFileSize(document.size)}"

            // Set modification date
            val dateFormatter = DateTimeFormatter.ofPattern("MMM dd, yyyy")
            val formattedDate = document.modifiedDate.format(dateFormatter)
            documentDate.text = "Modified: $formattedDate"
        }
    }

    private class DocumentDiffCallback : DiffUtil.ItemCallback<DocumentFile>() {
        override fun areItemsTheSame(oldItem: DocumentFile, newItem: DocumentFile): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: DocumentFile, newItem: DocumentFile): Boolean {
            return oldItem == newItem
        }
    }
}
