package com.krishna.document.utils

import java.io.File
import java.text.DecimalFormat

object FileUtils {
    
    fun formatFileSize(size: Long): String {
        if (size <= 0) return "0 B"
        
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (Math.log10(size.toDouble()) / Math.log10(1024.0)).toInt()
        
        return DecimalFormat("#,##0.#").format(size / Math.pow(1024.0, digitGroups.toDouble())) + " " + units[digitGroups]
    }

    fun formatFileName(fileName: String, maxLength: Int = 30): String {
        return if (fileName.length > maxLength) {
            fileName.take(maxLength - 3) + "..."
        } else {
            fileName
        }
    }

    fun getFileExtension(fileName: String): String {
        return fileName.substringAfterLast(".", "").lowercase()
    }

    fun generateUniqueFileName(originalName: String, destinationDir: File): String {
        val file = File(destinationDir, originalName)
        if (!file.exists()) {
            return originalName
        }

        val name = file.nameWithoutExtension
        val ext = file.extension
        var counter = 1
        
        while (File(destinationDir, "$name($counter).$ext").exists()) {
            counter++
        }

        return "$name($counter).$ext"
    }

    fun deleteFileRecursive(file: File) {
        if (file.isDirectory) {
            file.listFiles()?.forEach { deleteFileRecursive(it) }
        }
        file.delete()
    }

    fun copyFile(source: File, destination: File) {
        source.inputStream().use { input ->
            destination.outputStream().use { output ->
                input.copyTo(output)
            }
        }
    }

    fun moveFile(source: File, destination: File) {
        copyFile(source, destination)
        source.delete()
    }

    fun isValidDocumentFile(file: File): Boolean {
        val validExtensions = listOf("pdf", "doc", "docx")
        return validExtensions.contains(file.extension.lowercase())
    }
}
