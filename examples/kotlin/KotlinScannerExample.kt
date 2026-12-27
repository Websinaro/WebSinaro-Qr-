package com.websinaro.qr.examples

import androidx.appcompat.app.AppCompatActivity
import androidx.camera.view.PreviewView
import com.websinaro.qr.core.model.QrConfig
import com.websinaro.qr.core.model.QrFormat
import com.websinaro.qr.core.model.QrPayload
import com.websinaro.qr.core.model.QrScanMode
import com.websinaro.qr.sdk.QrScanner

/**
 * Reference Kotlin integration for WebSinaro QR SDK.
 */
class KotlinScannerExample(
    activity: AppCompatActivity,
    previewView: PreviewView,
) {
    private val scanner = QrScanner(
        context = activity,
        lifecycleOwner = activity,
        previewView = previewView,
        config = QrConfig(
            supportedFormats = setOf(QrFormat.QR_CODE, QrFormat.DATA_MATRIX),
            scanMode = QrScanMode.CONTINUOUS,
            duplicateTimeoutMs = 1_500L,
        ),
    )
        .setErrorListener { error ->
            println("Error [${error.code.wireName}]: ${error.message}")
        }
        .setStateListener { state ->
            println("State: ${state.wireName}")
        }

    fun start() {
        scanner.start { result ->
            println(result.content)
            println(result.type)
            when (val payload = result.payload) {
                is QrPayload.Url -> println("Host: ${payload.host}")
                is QrPayload.Wifi -> println("SSID: ${payload.ssid}")
                is QrPayload.Contact -> println("Contact: ${payload.fullName}")
                else -> Unit
            }
        }
    }

    fun toggleTorch(enabled: Boolean) = scanner.setTorch(enabled)

    fun switchCamera() = scanner.switchCamera()

    fun stopAndRelease() {
        scanner.stop()
        scanner.release()
    }
}
