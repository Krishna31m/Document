package com.krishna.document.utils

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

object PermissionManager {
    
    fun getRequiredPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13+: Use more granular permissions
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO
            )
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Android 11+: Use MANAGE_EXTERNAL_STORAGE
            arrayOf(Manifest.permission.MANAGE_EXTERNAL_STORAGE)
        } else {
            // Android 10 and below
            arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            )
        }
    }
    
    /**
     * Check if the app has file access permissions
     * Returns true only if ALL required permissions are granted
     */
    fun hasFileAccessPermission(context: Context): Boolean {
        val permissions = getRequiredPermissions()
        
        // All permissions must be granted
        return permissions.all { permission ->
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }
    }
    
    /**
     * Alternate check - at least one permission is granted
     * Useful for fallback scenarios
     */
    fun hasAnyFileAccessPermission(context: Context): Boolean {
        val permissions = getRequiredPermissions()
        
        return permissions.any { permission ->
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }
    }
}

