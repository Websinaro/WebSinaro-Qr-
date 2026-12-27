package com.websinaro.qr.flutter

import android.content.Context
import android.view.View
import androidx.camera.view.PreviewView
import io.flutter.plugin.platform.PlatformView

/**
 * Wraps CameraX [PreviewView] for embedding inside Flutter via [io.flutter.plugin.platform.PlatformView].
 */
internal class QrPlatformView(
    context: Context,
    private val onPreviewReady: (PreviewView) -> Unit,
    private val onPreviewDisposed: (PreviewView) -> Unit,
) : PlatformView {

    private val previewView: PreviewView = PreviewView(context).apply {
        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        scaleType = PreviewView.ScaleType.FILL_CENTER
    }

    init {
        onPreviewReady(previewView)
    }

    override fun getView(): View = previewView

    override fun dispose() {
        onPreviewDisposed(previewView)
    }
}
