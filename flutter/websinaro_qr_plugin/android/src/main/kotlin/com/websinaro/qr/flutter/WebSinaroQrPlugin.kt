package com.websinaro.qr.flutter

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.lifecycle.LifecycleOwner
import com.websinaro.qr.core.model.QrCameraFacing
import com.websinaro.qr.core.model.QrConfig
import com.websinaro.qr.core.model.QrErrorCode
import com.websinaro.qr.core.model.QrFormat
import com.websinaro.qr.core.model.QrScanMode
import com.websinaro.qr.core.model.QrScannerException
import com.websinaro.qr.core.model.QrScannerState
import com.websinaro.qr.core.util.QrResultSerializer
import com.websinaro.qr.sdk.QrImageScanner
import com.websinaro.qr.sdk.QrPermissions
import com.websinaro.qr.sdk.QrScanner
import io.flutter.embedding.engine.plugins.FlutterPlugin
import io.flutter.embedding.engine.plugins.activity.ActivityAware
import io.flutter.embedding.engine.plugins.activity.ActivityPluginBinding
import io.flutter.plugin.common.EventChannel
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import io.flutter.plugin.common.PluginRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Production-hardened Flutter plugin bridge exposing the headless WebSinaro Android QR SDK.
 *
 * Key guarantees:
 * - `start()` resolves only when the camera reaches [QrScannerState.SCANNING] (or rejects on error).
 * - Activity config changes release the dying LifecycleOwner binding and resolve pending futures.
 * - Image decoding runs off the main thread on [Dispatchers.IO].
 * - All [EventChannel.EventSink] emissions are marshalled onto the Android main thread.
 */
class WebSinaroQrPlugin :
    FlutterPlugin,
    ActivityAware,
    MethodChannel.MethodCallHandler,
    PluginRegistry.RequestPermissionsResultListener {

    private lateinit var appContext: Context
    private lateinit var methodChannel: MethodChannel
    private lateinit var resultsEventChannel: EventChannel
    private lateinit var stateEventChannel: EventChannel

    private val mainHandler = Handler(Looper.getMainLooper())

    private var activity: Activity? = null
    private var activityBinding: ActivityPluginBinding? = null
    private var previewView: PreviewView? = null
    private var scanner: QrScanner? = null

    @Volatile
    private var resultsSink: EventChannel.EventSink? = null

    @Volatile
    private var stateSink: EventChannel.EventSink? = null

    private var pendingPermissionResult: MethodChannel.Result? = null
    private var pendingStartResult: MethodChannel.Result? = null
    private var pendingStartCompleted = AtomicBoolean(true)
    private var pluginScope: CoroutineScope? = null

    override fun onAttachedToEngine(binding: FlutterPlugin.FlutterPluginBinding) {
        appContext = binding.applicationContext
        pluginScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

        methodChannel = MethodChannel(binding.binaryMessenger, QrChannelConstants.METHOD_CHANNEL)
        methodChannel.setMethodCallHandler(this)

        resultsEventChannel = EventChannel(
            binding.binaryMessenger,
            QrChannelConstants.RESULTS_EVENT_CHANNEL,
        )
        resultsEventChannel.setStreamHandler(object : EventChannel.StreamHandler {
            override fun onListen(arguments: Any?, events: EventChannel.EventSink?) {
                resultsSink = events
            }

            override fun onCancel(arguments: Any?) {
                resultsSink = null
            }
        })

        stateEventChannel = EventChannel(
            binding.binaryMessenger,
            QrChannelConstants.STATE_EVENT_CHANNEL,
        )
        stateEventChannel.setStreamHandler(object : EventChannel.StreamHandler {
            override fun onListen(arguments: Any?, events: EventChannel.EventSink?) {
                stateSink = events
                emitState((scanner?.state ?: QrScannerState.IDLE).wireName)
            }

            override fun onCancel(arguments: Any?) {
                stateSink = null
            }
        })

        binding.platformViewRegistry.registerViewFactory(
            QrChannelConstants.PREVIEW_VIEW_TYPE,
            QrPlatformViewFactory(
                onPreviewReady = { view -> previewView = view },
                onPreviewDisposed = { view ->
                    if (previewView === view) {
                        completePendingStartError(
                            QrErrorCode.CAMERA_START_FAILED.wireName,
                            "Preview view disposed before camera became ready.",
                        )
                        releaseScanner()
                        previewView = null
                    }
                },
            ),
        )
    }

    override fun onDetachedFromEngine(binding: FlutterPlugin.FlutterPluginBinding) {
        completePendingPermissionWithError("Plugin engine detached before permission response.")
        completePendingStartError(
            QrErrorCode.SCANNER_RELEASED.wireName,
            "Plugin engine detached before scanner started.",
        )
        releaseScanner()
        pluginScope?.cancel()
        pluginScope = null
        methodChannel.setMethodCallHandler(null)
        resultsEventChannel.setStreamHandler(null)
        stateEventChannel.setStreamHandler(null)
        resultsSink = null
        stateSink = null
    }

    override fun onAttachedToActivity(binding: ActivityPluginBinding) {
        activityBinding = binding
        activity = binding.activity
        binding.addRequestPermissionsResultListener(this)
    }

    override fun onDetachedFromActivityForConfigChanges() {
        // Release the binding attached to the old Activity LifecycleOwner so rotation never leaks.
        completePendingPermissionWithError("Activity recreated for configuration change.")
        completePendingStartError(
            QrErrorCode.CAMERA_START_FAILED.wireName,
            "Activity recreated before camera became ready.",
        )
        releaseScanner()
        detachActivity()
    }

    override fun onReattachedToActivityForConfigChanges(binding: ActivityPluginBinding) {
        onAttachedToActivity(binding)
    }

    override fun onDetachedFromActivity() {
        completePendingPermissionWithError("Activity detached before permission response.")
        completePendingStartError(
            QrErrorCode.CAMERA_START_FAILED.wireName,
            "Activity detached before camera became ready.",
        )
        releaseScanner()
        detachActivity()
    }

    private fun detachActivity() {
        activityBinding?.removeRequestPermissionsResultListener(this)
        activityBinding = null
        activity = null
    }

    private fun completePendingPermissionWithError(message: String) {
        val pending = pendingPermissionResult ?: return
        pendingPermissionResult = null
        runOnMain {
            try {
                pending.error(QrErrorCode.PERMISSION_DENIED.wireName, message, null)
            } catch (_: IllegalStateException) {
                // Reply already submitted
            }
        }
    }

    private fun completePendingStartSuccess() {
        if (!pendingStartCompleted.compareAndSet(false, true)) return
        val pending = pendingStartResult ?: return
        pendingStartResult = null
        runOnMain {
            try {
                pending.success(null)
            } catch (_: IllegalStateException) {
                // Reply already submitted
            }
        }
    }

    private fun completePendingStartError(code: String, message: String) {
        if (!pendingStartCompleted.compareAndSet(false, true)) return
        val pending = pendingStartResult ?: return
        pendingStartResult = null
        runOnMain {
            try {
                pending.error(code, message, null)
            } catch (_: IllegalStateException) {
                // Reply already submitted
            }
        }
    }

    override fun onMethodCall(call: MethodCall, result: MethodChannel.Result) {
        when (call.method) {
            "hasCameraPermission" -> {
                result.success(QrPermissions.hasCameraPermission(appContext))
            }
            "requestCameraPermission" -> handleRequestCameraPermission(result)
            "start" -> handleStart(call, result)
            "stop" -> {
                completePendingStartError(
                    QrErrorCode.CAMERA_START_FAILED.wireName,
                    "Scanner stopped before camera became ready.",
                )
                scanner?.stop()
                result.success(null)
            }
            "setTorch" -> handleSetTorch(call, result)
            "switchCamera" -> {
                val active = scanner
                if (active == null) {
                    result.error(
                        QrErrorCode.SCANNER_RELEASED.wireName,
                        "Scanner has not been started.",
                        null,
                    )
                } else {
                    active.switchCamera()
                    result.success(active.cameraFacing.wireName)
                }
            }
            "resetDuplicateFilter" -> {
                scanner?.resetDuplicateFilter()
                result.success(null)
            }
            "scanImagePath" -> handleScanImagePath(call, result)
            "release" -> {
                completePendingStartError(
                    QrErrorCode.SCANNER_RELEASED.wireName,
                    "Scanner released before camera became ready.",
                )
                releaseScanner()
                result.success(null)
            }
            else -> result.notImplemented()
        }
    }

    private fun handleRequestCameraPermission(result: MethodChannel.Result) {
        if (QrPermissions.hasCameraPermission(appContext)) {
            result.success(true)
            return
        }
        val currentActivity = activity
        if (currentActivity == null) {
            result.error(
                QrErrorCode.PERMISSION_DENIED.wireName,
                "No foreground Activity available to request camera permission.",
                null,
            )
            return
        }
        if (pendingPermissionResult != null) {
            result.error(
                QrErrorCode.SESSION_ALREADY_ACTIVE.wireName,
                "A camera permission request is already in progress.",
                null,
            )
            return
        }
        pendingPermissionResult = result
        ActivityCompat.requestPermissions(
            currentActivity,
            arrayOf(QrPermissions.CAMERA_PERMISSION),
            QrChannelConstants.CAMERA_PERMISSION_REQUEST_CODE,
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ): Boolean {
        if (requestCode != QrChannelConstants.CAMERA_PERMISSION_REQUEST_CODE) {
            return false
        }
        val granted = grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        val pending = pendingPermissionResult
        pendingPermissionResult = null
        pending?.success(granted)
        return true
    }

    private fun handleStart(call: MethodCall, result: MethodChannel.Result) {
        val currentActivity = activity
        val lifecycleOwner = currentActivity as? LifecycleOwner
        val preview = previewView

        if (lifecycleOwner == null) {
            result.error(
                QrErrorCode.CAMERA_START_FAILED.wireName,
                "Host Activity must implement LifecycleOwner.",
                null,
            )
            return
        }
        if (preview == null) {
            result.error(
                QrErrorCode.CAMERA_START_FAILED.wireName,
                "QrScannerPreview widget must be mounted before calling start().",
                null,
            )
            return
        }
        if (!QrPermissions.hasCameraPermission(appContext)) {
            result.error(
                QrErrorCode.PERMISSION_DENIED.wireName,
                "CAMERA permission has not been granted.",
                null,
            )
            return
        }
        if (!pendingStartCompleted.get()) {
            result.error(
                QrErrorCode.SESSION_ALREADY_ACTIVE.wireName,
                "Scanner start is already in progress.",
                null,
            )
            return
        }

        val config = parseConfig(call.arguments)
        releaseScanner()

        pendingStartResult = result
        pendingStartCompleted.set(false)

        val instance = QrScanner(
            context = currentActivity,
            lifecycleOwner = lifecycleOwner,
            previewView = preview,
            config = config,
        )
            .setStateListener { state ->
                emitState(state.wireName)
                if (state == QrScannerState.SCANNING) {
                    completePendingStartSuccess()
                }
            }
            .setErrorListener { error ->
                // If start() is still awaiting readiness, reject the start() future directly.
                if (!pendingStartCompleted.get()) {
                    completePendingStartError(error.code.wireName, error.message)
                }
                emitError(error.code.wireName, error.message)
            }

        scanner = instance
        instance.start { qrResult ->
            emitResult(QrResultSerializer.toMap(qrResult))
        }
    }

    private fun handleSetTorch(call: MethodCall, result: MethodChannel.Result) {
        val enabled = call.argument<Boolean>("enabled") ?: false
        val active = scanner
        if (active == null) {
            result.error(
                QrErrorCode.SCANNER_RELEASED.wireName,
                "Scanner has not been started.",
                null,
            )
            return
        }
        active.setTorch(enabled)
        result.success(null)
    }

    private fun handleScanImagePath(call: MethodCall, result: MethodChannel.Result) {
        val path = call.argument<String>("path")
        if (path.isNullOrBlank()) {
            result.error(
                QrErrorCode.INVALID_IMAGE.wireName,
                "Image path must not be blank.",
                null,
            )
            return
        }
        val configMap = call.argument<Map<String, Any?>>("config")
        val config = parseConfig(configMap)
        val scope = pluginScope ?: run {
            result.error(
                QrErrorCode.SCANNER_RELEASED.wireName,
                "Plugin engine is detached.",
                null,
            )
            return
        }

        scope.launch {
            try {
                val serialized = withContext(Dispatchers.IO) {
                    QrImageScanner.scanFilePath(path, config)
                        .map(QrResultSerializer::toMap)
                }
                result.success(serialized)
            } catch (e: QrScannerException) {
                result.error(e.code.wireName, e.message, null)
            } catch (e: Exception) {
                result.error(
                    QrErrorCode.DETECTION_FAILED.wireName,
                    e.message ?: "Failed to scan image file.",
                    null,
                )
            }
        }
    }

    private fun emitResult(payload: Map<String, Any?>) {
        runOnMain {
            try {
                resultsSink?.success(payload)
            } catch (_: Exception) {
                // Stream detached mid-emission
            }
        }
    }

    private fun emitError(code: String, message: String) {
        runOnMain {
            try {
                resultsSink?.error(code, message, null)
            } catch (_: Exception) {
                // Stream detached mid-emission
            }
        }
    }

    private fun emitState(stateName: String) {
        runOnMain {
            try {
                stateSink?.success(stateName)
            } catch (_: Exception) {
                // Stream detached mid-emission
            }
        }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private fun releaseScanner() {
        scanner?.release()
        scanner = null
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseConfig(raw: Any?): QrConfig {
        val map = raw as? Map<String, Any?> ?: return QrConfig.defaults()
        val formatNames = map["supportedFormats"] as? List<*>
        val formats = formatNames
            ?.mapNotNull { it as? String }
            ?.map(QrFormat::fromWireName)
            ?.filter { it != QrFormat.UNKNOWN }
            ?.toSet()
            ?.takeIf { it.isNotEmpty() }
            ?: setOf(QrFormat.QR_CODE)

        return QrConfig(
            supportedFormats = formats,
            scanMode = QrScanMode.fromWireName(map["scanMode"] as? String),
            cameraFacing = QrCameraFacing.fromWireName(map["cameraFacing"] as? String),
            duplicateTimeoutMs = ((map["duplicateTimeoutMs"] as? Number)?.toLong()
                ?: QrConfig.DEFAULT_DUPLICATE_TIMEOUT_MS).coerceAtLeast(0L),
            enableDuplicateFilter = map["enableDuplicateFilter"] as? Boolean ?: true,
            enableTorchByDefault = map["enableTorchByDefault"] as? Boolean ?: false,
            enableAutoFocus = map["enableAutoFocus"] as? Boolean ?: true,
            enableTapToFocus = map["enableTapToFocus"] as? Boolean ?: true,
        )
    }
}
