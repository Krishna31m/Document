package com.krishna.document.parser.spreadsheet

import com.krishna.document.model.DocumentContent
import com.krishna.document.model.DocumentPage
import com.krishna.document.parser.DocumentHandler
import org.apache.poi.ss.usermodel.WorkbookFactory
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ExcelHandler : DocumentHandler {
    
    override fun canHandle(file: File): Boolean {
        val ext = file.extension.lowercase()
        return ext == "xls" || ext == "xlsx"
    }

    override suspend fun readDocument(file: File): Result<DocumentContent> = withContext(Dispatchers.IO) {
        try {
            val workbook = WorkbookFactory.create(file)
            val sheet = workbook.getSheetAt(0)
            
            val text = StringBuilder()
            text.append("Sheet: ${sheet.sheetName}\n")
            text.append("=" .repeat(50)).append("\n\n")
            
            for (row in sheet) {
                for (cell in row) {
                    text.append(cell.toString()).append("\t")
                }
                text.append("\n")
            }
            
            val pages = calculatePages(text.toString())
            val metadata = mutableMapOf<String, String>()
            metadata["Sheet Name"] = sheet.sheetName
            metadata["Row Count"] = sheet.lastRowNum.toString()
            metadata["Column Count"] = sheet.getRow(0)?.lastCellNum?.toString() ?: "Unknown"
            
            workbook.close()
            
            Result.success(
                DocumentContent(
                    text = text.toString(),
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
            val workbook = WorkbookFactory.create(file)
            val sheet = workbook.getSheetAt(0)
            
            val rowsPerPage = 20
            val startRow = (pageNumber - 1) * rowsPerPage
            val endRow = minOf(startRow + rowsPerPage, sheet.lastRowNum)
            
            if (pageNumber < 1 || startRow >= sheet.lastRowNum) {
                workbook.close()
                return@withContext Result.failure(Exception("Invalid page number"))
            }
            
            val pageContent = StringBuilder()
            for (i in startRow..endRow) {
                val row = sheet.getRow(i)
                if (row != null) {
                    for (cell in row) {
                        pageContent.append(cell.toString()).append("\t")
                    }
                    pageContent.append("\n")
                }
            }
            
            workbook.close()
            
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
            val workbook = WorkbookFactory.create(file)
            val sheet = workbook.getSheetAt(0)
            val pages = mutableListOf<DocumentPage>()
            
            val rowsPerPage = 20
            var pageNumber = 1
            var startRow = 0
            
            while (startRow < sheet.lastRowNum) {
                val endRow = minOf(startRow + rowsPerPage, sheet.lastRowNum)
                val pageContent = StringBuilder()
                
                for (i in startRow..endRow) {
                    val row = sheet.getRow(i)
                    if (row != null) {
                        for (cell in row) {
                            pageContent.append(cell.toString()).append("\t")
                        }
                        pageContent.append("\n")
                    }
                }
                
                pages.add(DocumentPage(pageNumber = pageNumber, content = pageContent.toString()))
                startRow = endRow + 1
                pageNumber++
            }
            
            workbook.close()
            Result.success(pages)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun editDocument(file: File, content: String): Result<File> {
        return Result.failure(Exception("Excel editing not fully supported. Use desktop applications."))
    }

    override suspend fun save(file: File, outputPath: String): Result<File> {
        return Result.failure(Exception("Excel save not supported. Use desktop applications."))
    }

    override suspend fun extractText(file: File): Result<String> = withContext(Dispatchers.IO) {
        try {
            val workbook = WorkbookFactory.create(file)
            val sheet = workbook.getSheetAt(0)
            val text = StringBuilder()
            
            for (row in sheet) {
                for (cell in row) {
                    text.append(cell.toString()).append("\t")
                }
                text.append("\n")
            }
            
            workbook.close()
            Result.success(text.toString())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    private fun calculatePages(text: String): Int {
        val lines = text.split("\n").size
        val rowsPerPage = 20
        return (lines + rowsPerPage - 1) / rowsPerPage
    }
}
