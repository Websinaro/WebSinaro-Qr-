package com.websinaro.qr.flutter

import android.content.Context
import androidx.camera.view.PreviewView
import io.flutter.plugin.common.StandardMessageCodec
import io.flutter.plugin.platform.PlatformView
import io.flutter.plugin.platform.PlatformViewFactory

internal class QrPlatformViewFactory(
    private val onPreviewReady: (PreviewView) -> Unit,
    private val onPreviewDisposed: (PreviewView) -> Unit,
) : PlatformViewFactory(StandardMessageCodec.INSTANCE) {

    override fun create(context: Context, viewId: Int, args: Any?): PlatformView {
        return QrPlatformView(
            context = context,
            onPreviewReady = onPreviewReady,
            onPreviewDisposed = onPreviewDisposed,
        )
    }
}
