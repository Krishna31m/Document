package com.krishna.document.parser.presentation

import com.krishna.document.model.DocumentContent
import com.krishna.document.model.DocumentPage
import com.krishna.document.parser.DocumentHandler
import org.apache.poi.xslf.usermodel.XMLSlideShow
import org.apache.poi.xslf.usermodel.XSLFSlide
import org.apache.poi.hslf.usermodel.HSLFSlideShow
import org.apache.poi.hslf.usermodel.HSLFSlide
import org.apache.poi.sl.usermodel.TextShape
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PowerPointHandler : DocumentHandler {
    
    override fun canHandle(file: File): Boolean {
        val ext = file.extension.lowercase()
        return ext == "pptx" || ext == "ppt" || ext == "odp"
    }

    override suspend fun readDocument(file: File): Result<DocumentContent> = withContext(Dispatchers.IO) {
        try {
            val text = StringBuilder()
            val ext = file.extension.lowercase()
            
            when (ext) {
                "pptx" -> {
                    val slideShow = XMLSlideShow(file.inputStream())
                    text.append("Total Slides: ${slideShow.slides.size}\n")
                    text.append("=" .repeat(50)).append("\n\n")
                    
                    slideShow.slides.forEachIndexed { index, slide ->
                        text.append("Slide ${index + 1}:\n")
                        extractSlideText(slide, text)
                        text.append("\n---\n\n")
                    }
                    slideShow.close()
                }
                "ppt" -> {
                    val slideShow = HSLFSlideShow(file.inputStream())
                    text.append("Total Slides: ${slideShow.slides.size}\n")
                    text.append("=" .repeat(50)).append("\n\n")
                    
                    slideShow.slides.forEachIndexed { index, slide ->
                        text.append("Slide ${index + 1}:\n")
                        extractHSLFSlideText(slide, text)
                        text.append("\n---\n\n")
                    }
                    slideShow.close()
                }
            }
            
            val metadata = mapOf(
                "File Type" to "PowerPoint Presentation",
                "Format" to ext.uppercase(),
                "File Size" to "${file.length()} bytes"
            )
            
            Result.success(
                DocumentContent(
                    text = text.toString(),
                    pages = countSlides(file, ext),
                    metadata = metadata,
                    isEditable = false // Edit not supported for presentations
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getPage(file: File, pageNumber: Int): Result<DocumentPage> = withContext(Dispatchers.IO) {
        try {
            val ext = file.extension.lowercase()
            val content = StringBuilder()
            
            when (ext) {
                "pptx" -> {
                    val slideShow = XMLSlideShow(file.inputStream())
                    if (pageNumber < 1 || pageNumber > slideShow.slides.size) {
                        slideShow.close()
                        return@withContext Result.failure(Exception("Invalid slide number"))
                    }
                    
                    val slide = slideShow.slides[pageNumber - 1]
                    content.append("Slide $pageNumber:\n")
                    extractSlideText(slide, content)
                    slideShow.close()
                }
                "ppt" -> {
                    val slideShow = HSLFSlideShow(file.inputStream())
                    if (pageNumber < 1 || pageNumber > slideShow.slides.size) {
                        slideShow.close()
                        return@withContext Result.failure(Exception("Invalid slide number"))
                    }
                    
                    val slide = slideShow.slides[pageNumber - 1]
                    content.append("Slide $pageNumber:\n")
                    extractHSLFSlideText(slide, content)
                    slideShow.close()
                }
            }
            
            Result.success(
                DocumentPage(
                    pageNumber = pageNumber,
                    content = content.toString()
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getAllPages(file: File): Result<List<DocumentPage>> = withContext(Dispatchers.IO) {
        try {
            val pages = mutableListOf<DocumentPage>()
            val ext = file.extension.lowercase()
            
            when (ext) {
                "pptx" -> {
                    val slideShow = XMLSlideShow(file.inputStream())
                    slideShow.slides.forEachIndexed { index, slide ->
                        val content = StringBuilder()
                        content.append("Slide ${index + 1}:\n")
                        extractSlideText(slide, content)
                        pages.add(DocumentPage(pageNumber = index + 1, content = content.toString()))
                    }
                    slideShow.close()
                }
                "ppt" -> {
                    val slideShow = HSLFSlideShow(file.inputStream())
                    slideShow.slides.forEachIndexed { index, slide ->
                        val content = StringBuilder()
                        content.append("Slide ${index + 1}:\n")
                        extractHSLFSlideText(slide, content)
                        pages.add(DocumentPage(pageNumber = index + 1, content = content.toString()))
                    }
                    slideShow.close()
                }
            }
            
            Result.success(pages)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun editDocument(file: File, content: String): Result<File> {
        return Result.failure(Exception("PowerPoint editing not supported. View-only mode."))
    }

    override suspend fun save(file: File, outputPath: String): Result<File> {
        return Result.failure(Exception("PowerPoint save not supported."))
    }

    override suspend fun extractText(file: File): Result<String> = withContext(Dispatchers.IO) {
        try {
            val text = StringBuilder()
            val ext = file.extension.lowercase()
            
            when (ext) {
                "pptx" -> {
                    val slideShow = XMLSlideShow(file.inputStream())
                    slideShow.slides.forEachIndexed { index, slide ->
                        text.append("Slide ${index + 1}:\n")
                        extractSlideText(slide, text)
                        text.append("\n")
                    }
                    slideShow.close()
                }
                "ppt" -> {
                    val slideShow = HSLFSlideShow(file.inputStream())
                    slideShow.slides.forEachIndexed { index, slide ->
                        text.append("Slide ${index + 1}:\n")
                        extractHSLFSlideText(slide, text)
                        text.append("\n")
                    }
                    slideShow.close()
                }
            }
            
            Result.success(text.toString())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    private fun extractSlideText(slide: XSLFSlide, text: StringBuilder) {
        try {
            slide.shapes.forEach { shape ->
                if (shape is TextShape<*, *>) {
                    val shapeText = shape.text
                    if (!shapeText.isNullOrBlank()) {
                        text.append(shapeText).append("\n")
                    }
                }
            }
        } catch (e: Exception) {
            // Ignore extraction errors
        }
    }
    
    private fun extractHSLFSlideText(slide: HSLFSlide, text: StringBuilder) {
        try {
            slide.shapes.forEach { shape ->
                if (shape is TextShape<*, *>) {
                    val shapeText = shape.text
                    if (!shapeText.isNullOrBlank()) {
                        text.append(shapeText).append("\n")
                    }
                }
            }
        } catch (e: Exception) {
            // Ignore extraction errors
        }
    }
    
    private fun countSlides(file: File, ext: String): Int {
        return try {
            when (ext) {
                "pptx" -> {
                    val slideShow = XMLSlideShow(file.inputStream())
                    val count = slideShow.slides.size
                    slideShow.close()
                    count
                }
                "ppt" -> {
                    val slideShow = HSLFSlideShow(file.inputStream())
                    val count = slideShow.slides.size
                    slideShow.close()
                    count
                }
                else -> 0
            }
        } catch (e: Exception) {
            0
        }
    }
}
