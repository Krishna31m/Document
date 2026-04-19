package com.krishna.document.parser.pdf

import com.krishna.document.model.DocumentContent
import com.krishna.document.model.DocumentPage
import com.krishna.document.parser.DocumentHandler
import org.apache.pdfbox.Loader
import org.apache.pdfbox.text.PDFTextStripper
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PDFHandler : DocumentHandler {
    
    override fun canHandle(file: File): Boolean {
        return file.extension.lowercase() == "pdf"
    }

    override suspend fun readDocument(file: File): Result<DocumentContent> = withContext(Dispatchers.IO) {
        try {
            Loader.loadPDF(file).use { document ->
                val stripper = PDFTextStripper()
                val text = stripper.getText(document)
                val pages = document.numberOfPages
                
                val metadata = mapOf(
                    "Author" to (document.documentInformation?.author ?: "Unknown"),
                    "Title" to (document.documentInformation?.title ?: "Unknown"),
                    "Creator" to (document.documentInformation?.creator ?: "Unknown"),
                    "Producer" to (document.documentInformation?.producer ?: "Unknown")
                )
                
                Result.success(
                    DocumentContent(
                        text = text,
                        pages = pages,
                        metadata = metadata,
                        isEditable = false // PDFs in Android are better read-only
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getPage(file: File, pageNumber: Int): Result<DocumentPage> = withContext(Dispatchers.IO) {
        try {
            Loader.loadPDF(file).use { document ->
                if (pageNumber < 1 || pageNumber > document.numberOfPages) {
                    return@withContext Result.failure(Exception("Invalid page number"))
                }

                val stripper = PDFTextStripper()
                stripper.startPage = pageNumber
                stripper.endPage = pageNumber
                val text = stripper.getText(document)
                
                Result.success(
                    DocumentPage(
                        pageNumber = pageNumber,
                        content = text
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getAllPages(file: File): Result<List<DocumentPage>> = withContext(Dispatchers.IO) {
        try {
            Loader.loadPDF(file).use { document ->
                val pages = mutableListOf<DocumentPage>()
                val stripper = PDFTextStripper()
                
                for (i in 1..document.numberOfPages) {
                    stripper.startPage = i
                    stripper.endPage = i
                    val text = stripper.getText(document)
                    pages.add(DocumentPage(pageNumber = i, content = text))
                }
                
                Result.success(pages)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun editDocument(file: File, content: String): Result<File> {
        return Result.failure(Exception("Direct PDF editing not supported. Use annotations instead."))
    }

    override suspend fun save(file: File, outputPath: String): Result<File> {
        return Result.failure(Exception("PDF is read-only"))
    }

    override suspend fun extractText(file: File): Result<String> = withContext(Dispatchers.IO) {
        try {
            Loader.loadPDF(file).use { document ->
                val stripper = PDFTextStripper()
                val text = stripper.getText(document)
                Result.success(text)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
