package com.krishna.document.utils

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.krishna.document.worker.DocumentSyncWorker
import java.util.concurrent.TimeUnit

/**
 * Manages automatic document synchronization
 * Handles periodic background syncing of documents
 */
object SyncManager {
    
    private const val SYNC_WORK_NAME = "document_sync_work"
    private const val SYNC_INTERVAL_MINUTES = 15L // Sync every 15 minutes
    
    /**
     * Start periodic document synchronization
     * Runs in background and updates document list
     */
    fun startPeriodicSync(context: Context) {
        val syncRequest = PeriodicWorkRequestBuilder<DocumentSyncWorker>(
            repeatInterval = SYNC_INTERVAL_MINUTES,
            repeatIntervalTimeUnit = TimeUnit.MINUTES
        )
            .addTag(SYNC_WORK_NAME)
            .build()
        
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            SYNC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            syncRequest
        )
        
        android.util.Log.d("SyncManager", "Periodic sync started (every $SYNC_INTERVAL_MINUTES minutes)")
    }
    
    /**
     * Stop periodic synchronization
     */
    fun stopPeriodicSync(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(SYNC_WORK_NAME)
        android.util.Log.d("SyncManager", "Periodic sync stopped")
    }
    
    /**
     * Check if periodic sync is running
     */
    fun isSyncRunning(context: Context, onResult: (Boolean) -> Unit) {
        WorkManager.getInstance(context).getWorkInfosByTagLiveData(SYNC_WORK_NAME)
            .observeForever { workInfoList ->
                val isRunning = workInfoList.any { !it.state.isFinished }
                onResult(isRunning)
            }
    }
}
