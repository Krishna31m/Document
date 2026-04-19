package com.krishna.document.parser.web

import com.krishna.document.model.DocumentContent
import com.krishna.document.model.DocumentPage
import com.krishna.document.parser.DocumentHandler
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MarkdownHandler : DocumentHandler {
    
    override fun canHandle(file: File): Boolean {
        val ext = file.extension.lowercase()
        return ext == "md" || ext == "markdown"
    }

    override suspend fun readDocument(file: File): Result<DocumentContent> = withContext(Dispatchers.IO) {
        try {
            val text = file.readText()
            val lines = text.split("\n")
            val pages = calculatePages(lines.size)
            val title = extractTitle(text)
            
            Result.success(
                DocumentContent(
                    text = text,
                    pages = pages,
                    metadata = mapOf(
                        "File Type" to "Markdown",
                        "File Size" to "${file.length()} bytes",
                        "Title" to title,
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
            val lines = text.split("\n")
            val linesPerPage = 50
            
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
            val linesPerPage = 50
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
    
    private fun extractTitle(markdown: String): String {
        val lines = markdown.split("\n")
        for (line in lines) {
            if (line.startsWith("#")) {
                return line.replace(Regex("^#+\\s*"), "").trim()
            }
        }
        return "Untitled"
    }
    
    private fun calculatePages(lineCount: Int): Int {
        val linesPerPage = 50
        return (lineCount + linesPerPage - 1) / linesPerPage
    }
}

class XmlHandler : DocumentHandler {
    
    override fun canHandle(file: File): Boolean {
        return file.extension.lowercase() == "xml"
    }

    override suspend fun readDocument(file: File): Result<DocumentContent> = withContext(Dispatchers.IO) {
        try {
            val text = file.readText()
            val formattedText = formatXml(text)
            val lines = formattedText.split("\n")
            val pages = calculatePages(lines.size)
            
            Result.success(
                DocumentContent(
                    text = formattedText,
                    pages = pages,
                    metadata = mapOf(
                        "File Type" to "XML",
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
            val formattedText = formatXml(text)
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
            val formattedText = formatXml(text)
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
    
    private fun formatXml(xml: String): String {
        var indent = 0
        val result = StringBuilder()
        xml.trim().split(Regex(">(?=\\s*<)")).forEach { part ->
            val element = if (part.endsWith(">")) part else "$part>"
            
            when {
                element.startsWith("<?") -> {
                    result.append(element).append("\n")
                }
                element.startsWith("</") -> {
                    indent = maxOf(0, indent - 1)
                    result.append("  ".repeat(indent)).append(element).append("\n")
                }
                element.endsWith("/>") || element.startsWith("<!") -> {
                    result.append("  ".repeat(indent)).append(element).append("\n")
                }
                else -> {
                    result.append("  ".repeat(indent)).append(element).append("\n")
                    if (!element.startsWith("<!")) indent++
                }
            }
        }
        return result.toString()
    }
    
    private fun calculatePages(lineCount: Int): Int {
        val linesPerPage = 40
        return (lineCount + linesPerPage - 1) / linesPerPage
    }
}
