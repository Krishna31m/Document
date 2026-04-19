package com.krishna.document.converter

import com.krishna.document.model.DocumentFile
import com.krishna.document.model.DocumentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.pdfbox.Loader
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.font.PDType1Font
import org.apache.pdfbox.pdmodel.font.Standard14Fonts
import org.apache.poi.xwpf.usermodel.XWPFDocument
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

class DocumentConverter {

    suspend fun convertPDFToWord(pdfFile: File, outputPath: String): Result<File> = withContext(Dispatchers.IO) {
        try {
            val pdfDocument = Loader.loadPDF(pdfFile)
            
            // Alternative: Extract text directly
            val extractor = org.apache.pdfbox.text.PDFTextStripper()
            val text = extractor.getText(pdfDocument)
            
            val lines = text.split("\n")
            val wordDoc = XWPFDocument()
            lines.forEach { line ->
                if (line.isNotBlank()) {
                    wordDoc.createParagraph().createRun().setText(line)
                }
            }

            pdfDocument.close()

            val outputFile = File(outputPath)
            FileOutputStream(outputFile).use { fileOutputStream ->
                wordDoc.write(fileOutputStream)
            }
            wordDoc.close()

            Result.success(outputFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun convertWordToPDF(wordFile: File, outputPath: String): Result<File> = withContext(Dispatchers.IO) {
        try {
            val wordDocument = XWPFDocument(FileInputStream(wordFile))
            val pdfDocument = PDDocument()

            var currentPage: PDPage? = null
            var contentStream: PDPageContentStream? = null
            var yPosition = 750f
            val margin = 50f
            val pageHeight = 792f
            val lineHeight = 15f
            
            val font = PDType1Font(Standard14Fonts.FontName.HELVETICA)

            // Extract text from Word and write to PDF
            for (para in wordDocument.paragraphs) {
                val textContent = para.text
                if (textContent.isNotEmpty()) {
                    // Create new page if needed
                    if (currentPage == null) {
                        currentPage = PDPage()
                        pdfDocument.addPage(currentPage)
                        contentStream = PDPageContentStream(pdfDocument, currentPage)
                        contentStream.beginText()
                        contentStream.setFont(font, 12f)
                        contentStream.newLineAtOffset(margin, yPosition)
                    }

                    // Write text to page
                    try {
                        contentStream?.showText(textContent)
                        contentStream?.newLineAtOffset(0f, -lineHeight)
                        yPosition -= lineHeight
                    } catch (e: Exception) {
                        // Skip text that cannot be rendered (e.g. unsupported characters)
                    }

                    // Check if new page is needed
                    if (yPosition < margin) {
                        contentStream?.endText()
                        contentStream?.close()
                        
                        currentPage = PDPage()
                        pdfDocument.addPage(currentPage)
                        contentStream = PDPageContentStream(pdfDocument, currentPage)
                        contentStream.beginText()
                        contentStream.setFont(font, 12f)
                        contentStream.newLineAtOffset(margin, pageHeight - margin)
                        yPosition = pageHeight - margin - lineHeight
                    }
                }
            }

            if (contentStream != null) {
                contentStream.endText()
                contentStream.close()
            }

            wordDocument.close()

            val outputFile = File(outputPath)
            pdfDocument.save(outputFile)
            pdfDocument.close()

            Result.success(outputFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun convertDocument(
        sourceFile: DocumentFile,
        targetType: DocumentType,
        outputPath: String
    ): Result<File> = withContext(Dispatchers.IO) {
        return@withContext when {
            sourceFile.type == DocumentType.PDF && targetType == DocumentType.WORD -> {
                convertPDFToWord(sourceFile.file, outputPath)
            }
            sourceFile.type == DocumentType.WORD && targetType == DocumentType.PDF -> {
                convertWordToPDF(sourceFile.file, outputPath)
            }
            else -> Result.failure(Exception("Unsupported conversion: ${sourceFile.type} to $targetType"))
        }
    }
}
