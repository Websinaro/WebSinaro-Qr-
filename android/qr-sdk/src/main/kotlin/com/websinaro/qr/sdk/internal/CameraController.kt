package com.websinaro.qr.sdk.internal

import android.annotation.SuppressLint
import android.content.Context
import android.os.Looper
import android.view.MotionEvent
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.websinaro.qr.core.model.QrCameraFacing
import com.websinaro.qr.core.model.QrConfig
import com.websinaro.qr.core.model.QrError
import com.websinaro.qr.core.model.QrErrorCode
import com.websinaro.qr.sdk.QrCameraAvailability
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Owns CameraX binding, unbinding, torch, camera switching, and tap-to-focus.
 *
 * Uses a monotonically increasing generation counter to ignore stale async
 * [ProcessCameraProvider] callbacks after `unbind()`, `switchCamera()`, or `release()`,
 * and reports the actual resolved [QrCameraFacing] back to [com.websinaro.qr.sdk.QrScanner].
 */
internal class CameraController(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val previewView: PreviewView,
) {
    private val executorLock = Any()
    private val bindGeneration = AtomicLong(0L)
    private val isReleased = AtomicBoolean(false)

    @Volatile
    private var cameraProvider: ProcessCameraProvider? = null

    @Volatile
    private var camera: Camera? = null

    private var previewUseCase: Preview? = null
    private var imageAnalysisUseCase: ImageAnalysis? = null
    private var analysisExecutor: ExecutorService? = null

    @Volatile
    private var torchEnabled: Boolean = false

    fun bind(
        facing: QrCameraFacing,
        config: QrConfig,
        analyzer: ImageAnalysis.Analyzer,
        onBound: (QrCameraFacing) -> Unit,
        onError: (QrError) -> Unit,
    ) {
        if (isReleased.get()) return
        val generation = bindGeneration.incrementAndGet()

        val providerFuture = ProcessCameraProvider.getInstance(context)
        val mainExecutor = ContextCompat.getMainExecutor(context)

        providerFuture.addListener({
            if (isReleased.get() || generation != bindGeneration.get()) {
                return@addListener
            }
            if (lifecycleOwner.lifecycle.currentState == Lifecycle.State.DESTROYED) {
                return@addListener
            }

            try {
                val provider = providerFuture.get()
                if (isReleased.get() || generation != bindGeneration.get()) {
                    return@addListener
                }
                cameraProvider = provider

                val resolvedFacing = resolveAvailableFacing(provider, facing)
                    ?: run {
                        onError(
                            QrError(
                                QrErrorCode.CAMERA_UNAVAILABLE,
                                "No compatible camera lens found on this device.",
                            )
                        )
                        return@addListener
                    }

                val selector = when (resolvedFacing) {
                    QrCameraFacing.BACK -> CameraSelector.DEFAULT_BACK_CAMERA
                    QrCameraFacing.FRONT -> CameraSelector.DEFAULT_FRONT_CAMERA
                }

                val preview = Preview.Builder()
                    .build()
                    .also { it.surfaceProvider = previewView.surfaceProvider }

                val executor = ensureExecutor()
                if (executor == null) {
                    onError(
                        QrError(
                            QrErrorCode.SCANNER_RELEASED,
                            "Camera analyzer executor is unavailable.",
                        )
                    )
                    return@addListener
                }

                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                    .build()
                    .also { it.setAnalyzer(executor, analyzer) }

                provider.unbindAll()
                val boundCamera = provider.bindToLifecycle(
                    lifecycleOwner,
                    selector,
                    preview,
                    analysis,
                )

                previewUseCase = preview
                imageAnalysisUseCase = analysis
                camera = boundCamera

                if (config.enableTapToFocus) {
                    attachTapToFocus(boundCamera)
                }

                if (config.enableAutoFocus) {
                    triggerCenterAutoFocus(boundCamera)
                }

                if (torchEnabled && boundCamera.cameraInfo.hasFlashUnit()) {
                    enableTorchSafely(boundCamera, true, onError)
                } else {
                    torchEnabled = false
                }

                onBound(resolvedFacing)
            } catch (e: Exception) {
                if (isReleased.get() || generation != bindGeneration.get()) {
                    return@addListener
                }
                onError(
                    QrError(
                        QrErrorCode.CAMERA_START_FAILED,
                        e.message ?: "Failed to bind CameraX use cases.",
                        e,
                    )
                )
            }
        }, mainExecutor)
    }

    fun setTorch(enabled: Boolean, onError: ((QrError) -> Unit)? = null): QrError? {
        if (isReleased.get()) {
            return QrError(QrErrorCode.SCANNER_RELEASED, "CameraController has been released.")
        }
        val currentCamera = camera ?: run {
            torchEnabled = enabled
            return null
        }
        if (!currentCamera.cameraInfo.hasFlashUnit()) {
            torchEnabled = false
            return QrError(
                QrErrorCode.TORCH_UNAVAILABLE,
                "The active camera does not have a flash/torch unit.",
            )
        }
        torchEnabled = enabled
        enableTorchSafely(currentCamera, enabled, onError)
        return null
    }

    fun isTorchEnabled(): Boolean = torchEnabled

    fun unbind() {
        bindGeneration.incrementAndGet()
        try {
            imageAnalysisUseCase?.clearAnalyzer()
            cameraProvider?.unbindAll()
        } catch (_: Exception) {
            // Safe unbind during lifecycle teardown
        } finally {
            camera = null
            previewUseCase = null
            imageAnalysisUseCase = null
            torchEnabled = false
            previewView.setOnTouchListener(null)
        }
    }

    fun release() {
        if (!isReleased.compareAndSet(false, true)) return
        unbind()
        val executorToShutdown: ExecutorService?
        synchronized(executorLock) {
            executorToShutdown = analysisExecutor
            analysisExecutor = null
        }
        executorToShutdown?.let { executor ->
            executor.shutdown()
            if (Looper.myLooper() != Looper.getMainLooper()) {
                try {
                    executor.awaitTermination(250, TimeUnit.MILLISECONDS)
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                }
            }
        }
        cameraProvider = null
    }

    private fun ensureExecutor(): ExecutorService? = synchronized(executorLock) {
        if (isReleased.get()) return null
        val existing = analysisExecutor
        if (existing != null && !existing.isShutdown) {
            return existing
        }
        return Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "websinaro-qr-analyzer").apply { isDaemon = true }
        }.also { analysisExecutor = it }
    }

    private fun enableTorchSafely(
        boundCamera: Camera,
        enabled: Boolean,
        onError: ((QrError) -> Unit)?,
    ) {
        val future = boundCamera.cameraControl.enableTorch(enabled)
        if (onError != null) {
            future.addListener({
                try {
                    future.get()
                } catch (e: Exception) {
                    torchEnabled = false
                    onError(
                        QrError(
                            QrErrorCode.TORCH_UNAVAILABLE,
                            e.message ?: "Failed to update torch state.",
                            e,
                        )
                    )
                }
            }, ContextCompat.getMainExecutor(context))
        }
    }

    private fun resolveAvailableFacing(
        provider: ProcessCameraProvider,
        preferred: QrCameraFacing,
    ): QrCameraFacing? = when {
        QrCameraAvailability.isFacingAvailable(provider, preferred) -> preferred
        QrCameraAvailability.isFacingAvailable(provider, preferred.toggled()) -> preferred.toggled()
        else -> null
    }

    private fun triggerCenterAutoFocus(boundCamera: Camera) {
        val runFocus = {
            if (!isReleased.get() && camera === boundCamera) {
                val width = previewView.width.toFloat()
                val height = previewView.height.toFloat()
                if (width > 0f && height > 0f) {
                    try {
                        val point = previewView.meteringPointFactory.createPoint(
                            width / 2f,
                            height / 2f,
                        )
                        val action = FocusMeteringAction.Builder(
                            point,
                            FocusMeteringAction.FLAG_AF,
                        )
                            .setAutoCancelDuration(3, TimeUnit.SECONDS)
                            .build()
                        boundCamera.cameraControl.startFocusAndMetering(action)
                    } catch (_: Exception) {
                        // Ignore focus errors if camera unbound concurrently
                    }
                }
            }
        }
        if (previewView.width > 0 && previewView.height > 0) {
            runFocus()
        } else {
            previewView.post(runFocus)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachTapToFocus(boundCamera: Camera) {
        previewView.setOnTouchListener { _, event ->
            if (!isReleased.get() && camera === boundCamera && event.action == MotionEvent.ACTION_UP) {
                try {
                    val point = previewView.meteringPointFactory.createPoint(event.x, event.y)
                    val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF)
                        .setAutoCancelDuration(3, TimeUnit.SECONDS)
                        .build()
                    boundCamera.cameraControl.startFocusAndMetering(action)
                } catch (_: Exception) {
                    // Ignore transient focus errors on teardown
                }
            }
            true
        }
    }
}
