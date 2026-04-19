package com.krishna.document.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.krishna.document.data.DocumentScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Background worker for periodic document synchronization
 * Runs in the background to scan for new/updated documents
 */
class DocumentSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    
    private val documentScanner = DocumentScanner(context)
    
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        return@withContext try {
            // Scan all documents from device
            val result = documentScanner.scanDocumentsUsingMediaStore()
            
            if (result.isSuccess) {
                val documents = result.getOrNull() ?: emptyList()
                
                // If MediaStore returns empty, try file system scan
                val finalDocuments = if (documents.isEmpty()) {
                    documentScanner.scanAllDocuments().getOrNull() ?: emptyList()
                } else {
                    documents
                }
                
                // Log the sync (optional - for debugging)
                android.util.Log.d(
                    "DocumentSync",
                    "Successfully scanned ${finalDocuments.size} documents"
                )
                
                Result.success()
            } else {
                // If scan fails, retry
                Result.retry()
            }
        } catch (e: Exception) {
            // Log error and retry
            android.util.Log.e("DocumentSync", "Error during sync: ${e.message}", e)
            Result.retry()
        }
    }
}
