package com.krishna.document.parser.web

import com.krishna.document.model.DocumentContent
import com.krishna.document.model.DocumentPage
import com.krishna.document.parser.DocumentHandler
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class JsonHandler : DocumentHandler {
    
    override fun canHandle(file: File): Boolean {
        return file.extension.lowercase() == "json"
    }

    override suspend fun readDocument(file: File): Result<DocumentContent> = withContext(Dispatchers.IO) {
        try {
            val text = file.readText()
            val formattedText = formatJson(text)
            val lines = formattedText.split("\n")
            val pages = calculatePages(lines.size)
            
            Result.success(
                DocumentContent(
                    text = formattedText,
                    pages = pages,
                    metadata = mapOf(
                        "File Type" to "JSON",
                        "File Size" to "${file.length()} bytes",
                        "Lines" to lines.size.toString()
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
            val formattedText = formatJson(text)
            val lines = formattedText.split("\n")
            val linesPerPage = 40
            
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
            val formattedText = formatJson(text)
            val lines = formattedText.split("\n")
            val linesPerPage = 40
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
    
    private fun formatJson(json: String): String {
        // Simple JSON formatting
        var indent = 0
        val result = StringBuilder()
        var inString = false
        var escapeNext = false
        
        for (char in json) {
            when {
                escapeNext -> {
                    result.append(char)
                    escapeNext = false
                }
                char == '\\' && inString -> {
                    result.append(char)
                    escapeNext = true
                }
                char == '\"' -> {
                    result.append(char)
                    inString = !inString
                }
                !inString && char == '[' || char == '{' -> {
                    result.append(char).append("\n")
                    indent++
                    result.append("  ".repeat(indent))
                }
                !inString && char == ']' || char == '}' -> {
                    indent = maxOf(0, indent - 1)
                    result.append("\n").append("  ".repeat(indent)).append(char)
                }
                !inString && char == ',' -> {
                    result.append(char).append("\n").append("  ".repeat(indent))
                }
                !inString && char == ':' -> {
                    result.append(char).append(" ")
                }
                char.isWhitespace() && !inString -> {
                    // Skip unnecessary whitespace
                }
                else -> result.append(char)
            }
        }
        
        return result.toString()
    }
    
    private fun calculatePages(lineCount: Int): Int {
        val linesPerPage = 40
        return (lineCount + linesPerPage - 1) / linesPerPage
    }
}
