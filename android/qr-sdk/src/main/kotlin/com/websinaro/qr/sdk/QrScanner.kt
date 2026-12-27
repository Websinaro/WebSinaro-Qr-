package com.websinaro.qr.sdk

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.camera.view.PreviewView
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.websinaro.qr.core.filter.DuplicateScanFilter
import com.websinaro.qr.core.model.QrCameraFacing
import com.websinaro.qr.core.model.QrConfig
import com.websinaro.qr.core.model.QrError
import com.websinaro.qr.core.model.QrErrorCode
import com.websinaro.qr.core.model.QrResult
import com.websinaro.qr.core.model.QrScanMode
import com.websinaro.qr.core.model.QrScannerState
import com.websinaro.qr.sdk.internal.CameraController
import com.websinaro.qr.sdk.internal.MlKitBarcodeAnalyzer
import java.util.concurrent.atomic.AtomicReference

/**
 * Headless QR & barcode scanning engine for native Android (Kotlin & Java).
 *
 * The consuming application owns and styles the [PreviewView] and all overlay UI.
 * All detection executes locally on device via ML Kit. No frames or scan results
 * are uploaded or persisted by this SDK.
 *
 * Thread-safe lifecycle management guarantees no overlapping camera sessions,
 * automatic cleanup on `ON_DESTROY`, resolved lens-facing synchronization,
 * and memory wiping of the last scanned payload on `stop()` and `release()`.
 */
class QrScanner @JvmOverloads constructor(
    context: Context,
    private val lifecycleOwner: LifecycleOwner,
    previewView: PreviewView,
    private val config: QrConfig = QrConfig.defaults(),
) : DefaultLifecycleObserver {

    private val appContext: Context = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val stateRef = AtomicReference(QrScannerState.IDLE)
    private val lock = Any()

    private val cameraController = CameraController(appContext, lifecycleOwner, previewView)
    private val duplicateFilter = DuplicateScanFilter(
        timeoutMs = config.duplicateTimeoutMs,
        enabled = config.enableDuplicateFilter,
    )

    @Volatile
    private var currentFacing: QrCameraFacing = config.cameraFacing

    @Volatile
    private var analyzer: MlKitBarcodeAnalyzer? = null

    @Volatile
    private var scanListener: QrScanListener? = null

    @Volatile
    private var errorListener: QrErrorListener? = null

    @Volatile
    private var stateListener: QrStateListener? = null

    init {
        if (config.enableTorchByDefault) {
            cameraController.setTorch(true)
        }
        runOnMain {
            lifecycleOwner.lifecycle.addObserver(this)
        }
    }

    /** Current lifecycle state of this scanner instance. */
    val state: QrScannerState
        get() = stateRef.get()

    /** Active camera facing direction (updated if hardware fallback selects another lens). */
    val cameraFacing: QrCameraFacing
        get() = currentFacing

    /** Whether the camera torch/flash is currently enabled. */
    val isTorchEnabled: Boolean
        get() = cameraController.isTorchEnabled()

    /** Registers a callback for scanner errors. */
    fun setErrorListener(listener: QrErrorListener?): QrScanner = apply {
        errorListener = listener
    }

    /** Registers a callback for lifecycle state transitions. */
    fun setStateListener(listener: QrStateListener?): QrScanner = apply {
        stateListener = listener
    }

    /**
     * Starts real-time scanning with the provided [onResult] listener.
     *
     * Prevents multiple simultaneous active sessions. If already starting or scanning,
     * emits [QrErrorCode.SESSION_ALREADY_ACTIVE] to [errorListener].
     */
    fun start(onResult: QrScanListener) {
        synchronized(lock) {
            val currentState = stateRef.get()
            if (currentState == QrScannerState.RELEASED) {
                emitError(
                    QrError(
                        QrErrorCode.SCANNER_RELEASED,
                        "Cannot start a scanner after release() has been called.",
                    )
                )
                return
            }
            if (currentState == QrScannerState.STARTING || currentState == QrScannerState.SCANNING) {
                emitError(
                    QrError(
                        QrErrorCode.SESSION_ALREADY_ACTIVE,
                        "Scanner session is already active.",
                    )
                )
                return
            }

            if (!QrPermissions.hasCameraPermission(appContext)) {
                updateState(QrScannerState.ERROR)
                emitError(
                    QrError(
                        QrErrorCode.PERMISSION_DENIED,
                        "CAMERA permission has not been granted.",
                    )
                )
                return
            }

            if (!QrCameraAvailability.hasAnyCameraHardware(appContext)) {
                updateState(QrScannerState.ERROR)
                emitError(
                    QrError(
                        QrErrorCode.CAMERA_UNAVAILABLE,
                        "This device does not report any camera hardware.",
                    )
                )
                return
            }

            scanListener = onResult
            duplicateFilter.reset()
            updateState(QrScannerState.STARTING)
        }

        bindSession()
    }

    /**
     * Kotlin lambda overload for [start].
     */
    fun start(onResult: (QrResult) -> Unit) {
        start(QrScanListener { result -> onResult(result) })
    }

    /**
     * Stops scanning, wipes the last cached value, and releases active camera bindings
     * without permanently disposing the instance.
     */
    fun stop() {
        synchronized(lock) {
            val current = stateRef.get()
            if (current == QrScannerState.RELEASED || current == QrScannerState.STOPPED) {
                return
            }
            duplicateFilter.reset()
            val oldAnalyzer = analyzer
            analyzer = null
            oldAnalyzer?.close()
            updateState(QrScannerState.STOPPED)
        }
        runOnMain {
            val current = stateRef.get()
            if (current == QrScannerState.STOPPED || current == QrScannerState.RELEASED) {
                cameraController.unbind()
            }
        }
    }

    /**
     * Permanently releases all camera, analyzer, executor, cached payload, and lifecycle resources.
     * After calling [release], this instance cannot be restarted.
     */
    fun release() {
        synchronized(lock) {
            if (stateRef.get() == QrScannerState.RELEASED) return
            duplicateFilter.reset()
            val oldAnalyzer = analyzer
            analyzer = null
            oldAnalyzer?.close()
            scanListener = null
            errorListener = null
            updateState(QrScannerState.RELEASED)
            stateListener = null
        }
        runOnMain {
            cameraController.release()
            lifecycleOwner.lifecycle.removeObserver(this)
        }
    }

    /**
     * Enables or disables the device torch/flash.
     */
    fun setTorch(enabled: Boolean) {
        if (stateRef.get() == QrScannerState.RELEASED) {
            emitError(
                QrError(QrErrorCode.SCANNER_RELEASED, "Cannot toggle torch on released scanner.")
            )
            return
        }
        val err = cameraController.setTorch(enabled, onError = ::emitError)
        if (err != null) {
            emitError(err)
        }
    }

    /**
     * Switches between back and front cameras. If currently scanning, rebinds immediately.
     */
    fun switchCamera() {
        val shouldRebind: Boolean
        synchronized(lock) {
            if (stateRef.get() == QrScannerState.RELEASED) {
                emitError(
                    QrError(
                        QrErrorCode.SCANNER_RELEASED,
                        "Cannot switch camera on released scanner.",
                    )
                )
                return
            }
            currentFacing = currentFacing.toggled()
            val s = stateRef.get()
            shouldRebind = (s == QrScannerState.SCANNING || s == QrScannerState.STARTING)
        }
        if (shouldRebind) {
            bindSession()
        }
    }

    /**
     * Explicitly selects a camera facing direction.
     */
    fun setCameraFacing(facing: QrCameraFacing) {
        val shouldRebind: Boolean
        synchronized(lock) {
            if (stateRef.get() == QrScannerState.RELEASED || currentFacing == facing) return
            currentFacing = facing
            val s = stateRef.get()
            shouldRebind = (s == QrScannerState.SCANNING || s == QrScannerState.STARTING)
        }
        if (shouldRebind) {
            bindSession()
        }
    }

    /**
     * Clears the duplicate filter cache so the next frame can emit the same payload again.
     */
    fun resetDuplicateFilter() {
        duplicateFilter.reset()
    }

    override fun onDestroy(owner: LifecycleOwner) {
        release()
    }

    private fun bindSession() {
        val newAnalyzer = MlKitBarcodeAnalyzer(
            config = config,
            duplicateFilter = duplicateFilter,
            onResult = { result -> handleResult(result) },
            onError = { error -> emitError(error) },
        )

        val previousAnalyzer: MlKitBarcodeAnalyzer?
        synchronized(lock) {
            val s = stateRef.get()
            if (s == QrScannerState.RELEASED || s == QrScannerState.STOPPED) {
                newAnalyzer.close()
                return
            }
            previousAnalyzer = analyzer
            analyzer = newAnalyzer
        }
        previousAnalyzer?.close()

        runOnMain {
            val s = stateRef.get()
            if (s == QrScannerState.RELEASED || s == QrScannerState.STOPPED) {
                newAnalyzer.close()
                return@runOnMain
            }
            cameraController.bind(
                facing = currentFacing,
                config = config,
                analyzer = newAnalyzer,
                onBound = { resolvedFacing ->
                    synchronized(lock) {
                        currentFacing = resolvedFacing
                    }
                    val cur = stateRef.get()
                    if (cur == QrScannerState.STARTING || cur == QrScannerState.SCANNING) {
                        updateState(QrScannerState.SCANNING)
                    }
                },
                onError = { error ->
                    val cur = stateRef.get()
                    if (cur != QrScannerState.RELEASED && cur != QrScannerState.STOPPED) {
                        updateState(QrScannerState.ERROR)
                    }
                    emitError(error)
                },
            )
        }
    }

    private fun handleResult(result: QrResult) {
        val currentState = stateRef.get()
        if (currentState != QrScannerState.SCANNING) return

        val listener = scanListener ?: return
        runOnMain {
            if (stateRef.get() == QrScannerState.SCANNING) {
                listener.onResult(result)
                if (config.scanMode == QrScanMode.SINGLE) {
                    stop()
                }
            }
        }
    }

    private fun updateState(newState: QrScannerState) {
        val prev = stateRef.getAndSet(newState)
        if (prev != newState) {
            val listener = stateListener
            if (listener != null) {
                runOnMain { listener.onStateChanged(newState) }
            }
        }
    }

    private fun emitError(error: QrError) {
        val listener = errorListener ?: return
        runOnMain { listener.onError(error) }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }
}
