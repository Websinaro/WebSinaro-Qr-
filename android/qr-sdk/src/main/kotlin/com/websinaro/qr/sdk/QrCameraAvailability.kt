package com.websinaro.qr.sdk

import android.content.Context
import android.content.pm.PackageManager
import androidx.camera.core.CameraSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import com.websinaro.qr.core.model.QrCameraFacing

/**
 * Checks device camera hardware and lens availability without starting a session.
 */
object QrCameraAvailability {

    @JvmStatic
    fun hasAnyCameraHardware(context: Context): Boolean {
        val pm = context.packageManager
        return pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) ||
            pm.hasSystemFeature(PackageManager.FEATURE_CAMERA) ||
            pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_FRONT)
    }

    @JvmStatic
    fun hasFlashUnit(context: Context): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)

    @JvmStatic
    fun isFacingAvailable(
        cameraProvider: ProcessCameraProvider,
        facing: QrCameraFacing,
    ): Boolean {
        val selector = when (facing) {
            QrCameraFacing.BACK -> CameraSelector.DEFAULT_BACK_CAMERA
            QrCameraFacing.FRONT -> CameraSelector.DEFAULT_FRONT_CAMERA
        }
        return try {
            cameraProvider.hasCamera(selector)
        } catch (_: Exception) {
            false
        }
    }
}
