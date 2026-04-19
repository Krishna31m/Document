package com.krishna.document.parser.word

import com.krishna.document.model.DocumentContent
import com.krishna.document.model.DocumentPage
import com.krishna.document.parser.DocumentHandler
import org.apache.poi.xwpf.usermodel.XWPFDocument
import java.io.File
import java.io.FileInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class WordDocumentHandler : DocumentHandler {
    
    override fun canHandle(file: File): Boolean {
        val ext = file.extension.lowercase()
        return ext == "docx" || ext == "doc"
    }

    override suspend fun readDocument(file: File): Result<DocumentContent> = withContext(Dispatchers.IO) {
        try {
            val fis = FileInputStream(file)
            val document = XWPFDocument(fis)
            
            val text = document.paragraphs.joinToString("\n") { it.text }
            val pages = calculatePages(text)
            
            val metadata = mapOf(
                "Title" to (document.properties.coreProperties.title ?: "Unknown"),
                "Author" to (document.properties.coreProperties.creator ?: "Unknown"),
                "Subject" to (document.properties.coreProperties.subject ?: "Unknown"),
                "Keywords" to (document.properties.coreProperties.keywords ?: "Unknown")
            )
            
            document.close()
            fis.close()
            
            Result.success(
                DocumentContent(
                    text = text,
                    pages = pages,
                    metadata = metadata,
                    isEditable = true
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getPage(file: File, pageNumber: Int): Result<DocumentPage> = withContext(Dispatchers.IO) {
        try {
            val fis = FileInputStream(file)
            val document = XWPFDocument(fis)
            val textPerParagraph = document.paragraphs.map { it.text }
            
            // Simple page calculation based on character count
            val charsPerPage = 2500 // Approximate
            var currentPage = 1
            var charCount = 0
            val pageContent = StringBuilder()
            
            for (para in textPerParagraph) {
                charCount += para.length
                if (charCount > pageNumber * charsPerPage) {
                    currentPage++
                }
                if (currentPage == pageNumber) {
                    pageContent.append(para).append("\n")
                }
            }
            
            document.close()
            fis.close()
            
            Result.success(
                DocumentPage(
                    pageNumber = pageNumber,
                    content = pageContent.toString()
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getAllPages(file: File): Result<List<DocumentPage>> = withContext(Dispatchers.IO) {
        try {
            val fis = FileInputStream(file)
            val document = XWPFDocument(fis)
            val text = document.paragraphs.joinToString("\n") { it.text }
            
            val pages = mutableListOf<DocumentPage>()
            val charsPerPage = 2500
            var currentPage = 1
            var charCount = 0
            val pageContent = StringBuilder()
            
            for (para in document.paragraphs) {
                val paraText = para.text
                charCount += paraText.length
                
                if (charCount > currentPage * charsPerPage && pageContent.isNotEmpty()) {
                    pages.add(
                        DocumentPage(
                            pageNumber = currentPage,
                            content = pageContent.toString()
                        )
                    )
                    pageContent.clear()
                    currentPage++
                }
                pageContent.append(paraText).append("\n")
            }
            
            if (pageContent.isNotEmpty()) {
                pages.add(
                    DocumentPage(
                        pageNumber = currentPage,
                        content = pageContent.toString()
                    )
                )
            }
            
            document.close()
            fis.close()
            
            Result.success(pages)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun editDocument(file: File, content: String): Result<File> = withContext(Dispatchers.IO) {
        try {
            val fis = FileInputStream(file)
            val document = XWPFDocument(fis)
            
            // Create new document with new content
            val newDocument = XWPFDocument()
            val lines = content.split("\n")
            lines.forEach { line ->
                newDocument.createParagraph().createRun().setText(line)
            }
            
            // Save to temporary file
            val outputFile = File(file.parent, "${file.nameWithoutExtension}_edited.docx")
            val fos = java.io.FileOutputStream(outputFile)
            newDocument.write(fos)
            fos.close()
            newDocument.close()
            document.close()
            fis.close()
            
            Result.success(outputFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun save(file: File, outputPath: String): Result<File> = withContext(Dispatchers.IO) {
        try {
            val outputFile = File(outputPath)
            file.copyTo(outputFile, overwrite = true)
            Result.success(outputFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun extractText(file: File): Result<String> = withContext(Dispatchers.IO) {
        try {
            val fis = FileInputStream(file)
            val document = XWPFDocument(fis)
            val text = document.paragraphs.joinToString("\n") { it.text }
            document.close()
            fis.close()
            Result.success(text)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun calculatePages(text: String): Int {
        val charsPerPage = 2500 // Approximate characters per page
        return maxOf(1, (text.length + charsPerPage - 1) / charsPerPage)
    }
}
