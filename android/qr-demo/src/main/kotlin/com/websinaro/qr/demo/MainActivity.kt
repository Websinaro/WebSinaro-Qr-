package com.websinaro.qr.demo

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.view.PreviewView
import androidx.lifecycle.lifecycleScope
import com.websinaro.qr.core.model.QrConfig
import com.websinaro.qr.core.model.QrResult
import com.websinaro.qr.core.model.QrScanMode
import com.websinaro.qr.sdk.QrImageScanner
import com.websinaro.qr.sdk.QrPermissions
import com.websinaro.qr.sdk.QrScanner
import kotlinx.coroutines.launch

/**
 * Native Android demonstration app proving headless integration with WebSinaro QR SDK.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var previewView: PreviewView
    private lateinit var statusText: TextView
    private lateinit var resultTypeText: TextView
    private lateinit var resultContentText: TextView
    private lateinit var copyButton: Button
    private lateinit var torchButton: Button

    private lateinit var scanner: QrScanner
    private var lastResult: QrResult? = null
    private var torchEnabled = false

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startScanning()
        } else {
            statusText.text = getString(R.string.status_permission_denied)
        }
    }

    private val imagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        lifecycleScope.launch {
            try {
                val results = QrImageScanner.scanUri(this@MainActivity, uri)
                if (results.isEmpty()) {
                    Toast.makeText(
                        this@MainActivity,
                        getString(R.string.msg_no_qr_found),
                        Toast.LENGTH_SHORT,
                    ).show()
                } else {
                    displayResult(results.first())
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@MainActivity,
                    e.message ?: getString(R.string.msg_scan_error),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        previewView = findViewById(R.id.previewView)
        statusText = findViewById(R.id.statusText)
        resultTypeText = findViewById(R.id.resultTypeText)
        resultContentText = findViewById(R.id.resultContentText)
        copyButton = findViewById(R.id.copyButton)
        torchButton = findViewById(R.id.torchButton)

        scanner = QrScanner(
            context = this,
            lifecycleOwner = this,
            previewView = previewView,
            config = QrConfig(
                scanMode = QrScanMode.CONTINUOUS,
                duplicateTimeoutMs = 1_500L,
            ),
        )
            .setStateListener { state ->
                statusText.text = getString(R.string.status_format, state.wireName)
            }
            .setErrorListener { error ->
                Toast.makeText(this, "${error.code.wireName}: ${error.message}", Toast.LENGTH_SHORT)
                    .show()
            }

        findViewById<Button>(R.id.startButton).setOnClickListener {
            if (QrPermissions.hasCameraPermission(this)) {
                startScanning()
            } else {
                cameraPermissionLauncher.launch(QrPermissions.CAMERA_PERMISSION)
            }
        }

        findViewById<Button>(R.id.stopButton).setOnClickListener {
            scanner.stop()
            torchEnabled = false
            updateTorchLabel()
        }

        torchButton.setOnClickListener {
            torchEnabled = !torchEnabled
            scanner.setTorch(torchEnabled)
            updateTorchLabel()
        }

        findViewById<Button>(R.id.switchCameraButton).setOnClickListener {
            scanner.switchCamera()
            torchEnabled = false
            updateTorchLabel()
        }

        findViewById<Button>(R.id.galleryButton).setOnClickListener {
            imagePickerLauncher.launch("image/*")
        }

        copyButton.setOnClickListener {
            val content = lastResult?.content ?: return@setOnClickListener
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("QR Result", content))
            Toast.makeText(this, getString(R.string.msg_copied), Toast.LENGTH_SHORT).show()
        }
    }

    private fun startScanning() {
        scanner.start { result ->
            displayResult(result)
        }
    }

    private fun displayResult(result: QrResult) {
        lastResult = result
        resultTypeText.text = getString(
            R.string.result_type_format,
            result.type.wireName.uppercase(),
            result.format.wireName.uppercase(),
        )
        resultContentText.text = result.content
        copyButton.isEnabled = true
    }

    private fun updateTorchLabel() {
        torchButton.text = if (torchEnabled) {
            getString(R.string.btn_torch_off)
        } else {
            getString(R.string.btn_torch_on)
        }
    }

    override fun onDestroy() {
        scanner.release()
        super.onDestroy()
    }
}
