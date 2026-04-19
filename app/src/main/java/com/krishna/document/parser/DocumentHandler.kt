package com.krishna.document.parser

import com.krishna.document.model.DocumentContent
import com.krishna.document.model.DocumentFile
import com.krishna.document.model.DocumentPage
import java.io.File

interface DocumentHandler {
    /**
     * Checks if this handler can process the given file
     */
    fun canHandle(file: File): Boolean

    /**
     * Reads document content from file
     */
    suspend fun readDocument(file: File): Result<DocumentContent>

    /**
     * Gets a specific page from the document
     */
    suspend fun getPage(file: File, pageNumber: Int): Result<DocumentPage>

    /**
     * Gets all pages from the document
     */
    suspend fun getAllPages(file: File): Result<List<DocumentPage>>

    /**
     * Edits document content (adds/modifies text)
     */
    suspend fun editDocument(file: File, content: String): Result<File>

    /**
     * Saves modified document
     */
    suspend fun save(file: File, outputPath: String): Result<File>

    /**
     * Extracts text from document
     */
    suspend fun extractText(file: File): Result<String>
}

sealed class DocumentResult<T> {
    data class Success<T>(val data: T) : DocumentResult<T>()
    data class Error<T>(val exception: Exception, val message: String = "") : DocumentResult<T>()
    class Loading<T> : DocumentResult<T>()
}
