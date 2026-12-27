package com.websinaro.qr.sdk

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

/**
 * Utility helpers for checking camera permission status.
 */
object QrPermissions {
    const val CAMERA_PERMISSION: String = Manifest.permission.CAMERA

    @JvmStatic
    fun hasCameraPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, CAMERA_PERMISSION) ==
            PackageManager.PERMISSION_GRANTED
}
