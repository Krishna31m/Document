package com.krishna.document.parser.spreadsheet

import com.krishna.document.model.DocumentContent
import com.krishna.document.model.DocumentPage
import com.krishna.document.parser.DocumentHandler
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CsvHandler : DocumentHandler {
    
    override fun canHandle(file: File): Boolean {
        return file.extension.lowercase() == "csv"
    }

    override suspend fun readDocument(file: File): Result<DocumentContent> = withContext(Dispatchers.IO) {
        try {
            val text = file.readText()
            val lines = text.split("\n")
            val pages = calculatePages(lines.size)
            
            Result.success(
                DocumentContent(
                    text = text,
                    pages = pages,
                    metadata = mapOf(
                        "File Size" to "${file.length()} bytes",
                        "Rows" to lines.size.toString(),
                        "Format" to "CSV (Comma-Separated Values)"
                    ),
                    isEditable = true
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getPage(file: File, pageNumber: Int): Result<DocumentPage> = withContext(Dispatchers.IO) {
        try {
            val text = file.readText()
            val lines = text.split("\n")
            val linesPerPage = 20
            
            val startLine = (pageNumber - 1) * linesPerPage
            val endLine = minOf(startLine + linesPerPage, lines.size)
            
            if (pageNumber < 1 || startLine >= lines.size) {
                return@withContext Result.failure(Exception("Invalid page number"))
            }
            
            val pageContent = lines.subList(startLine, endLine).joinToString("\n")
            
            Result.success(
                DocumentPage(
                    pageNumber = pageNumber,
                    content = pageContent
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getAllPages(file: File): Result<List<DocumentPage>> = withContext(Dispatchers.IO) {
        try {
            val text = file.readText()
            val lines = text.split("\n")
            val linesPerPage = 20
            val pages = mutableListOf<DocumentPage>()
            
            var pageNumber = 1
            for (i in lines.indices step linesPerPage) {
                val endIdx = minOf(i + linesPerPage, lines.size)
                val pageContent = lines.subList(i, endIdx).joinToString("\n")
                pages.add(DocumentPage(pageNumber = pageNumber, content = pageContent))
                pageNumber++
            }
            
            Result.success(pages)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun editDocument(file: File, content: String): Result<File> = withContext(Dispatchers.IO) {
        try {
            file.writeText(content)
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun save(file: File, outputPath: String): Result<File> = withContext(Dispatchers.IO) {
        try {
            val text = file.readText()
            val outputFile = File(outputPath)
            outputFile.writeText(text)
            Result.success(outputFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun extractText(file: File): Result<String> = withContext(Dispatchers.IO) {
        try {
            val text = file.readText()
            Result.success(text)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    private fun calculatePages(lineCount: Int): Int {
        val linesPerPage = 20
        return (lineCount + linesPerPage - 1) / linesPerPage
    }
}
