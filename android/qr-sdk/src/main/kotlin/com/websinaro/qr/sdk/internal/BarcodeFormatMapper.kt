package com.websinaro.qr.sdk.internal

import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.common.Barcode
import com.websinaro.qr.core.model.QrFormat

/**
 * Internal bridge between WebSinaro [QrFormat] and ML Kit [Barcode] format constants.
 */
internal object BarcodeFormatMapper {

    fun toMlKitFormat(format: QrFormat): Int = when (format) {
        QrFormat.QR_CODE -> Barcode.FORMAT_QR_CODE
        QrFormat.AZTEC -> Barcode.FORMAT_AZTEC
        QrFormat.DATA_MATRIX -> Barcode.FORMAT_DATA_MATRIX
        QrFormat.PDF417 -> Barcode.FORMAT_PDF417
        QrFormat.CODE_128 -> Barcode.FORMAT_CODE_128
        QrFormat.CODE_39 -> Barcode.FORMAT_CODE_39
        QrFormat.CODE_93 -> Barcode.FORMAT_CODE_93
        QrFormat.CODABAR -> Barcode.FORMAT_CODABAR
        QrFormat.EAN_13 -> Barcode.FORMAT_EAN_13
        QrFormat.EAN_8 -> Barcode.FORMAT_EAN_8
        QrFormat.ITF -> Barcode.FORMAT_ITF
        QrFormat.UPC_A -> Barcode.FORMAT_UPC_A
        QrFormat.UPC_E -> Barcode.FORMAT_UPC_E
        QrFormat.UNKNOWN -> Barcode.FORMAT_ALL_FORMATS
    }

    fun fromMlKitFormat(mlKitFormat: Int): QrFormat = when (mlKitFormat) {
        Barcode.FORMAT_QR_CODE -> QrFormat.QR_CODE
        Barcode.FORMAT_AZTEC -> QrFormat.AZTEC
        Barcode.FORMAT_DATA_MATRIX -> QrFormat.DATA_MATRIX
        Barcode.FORMAT_PDF417 -> QrFormat.PDF417
        Barcode.FORMAT_CODE_128 -> QrFormat.CODE_128
        Barcode.FORMAT_CODE_39 -> QrFormat.CODE_39
        Barcode.FORMAT_CODE_93 -> QrFormat.CODE_93
        Barcode.FORMAT_CODABAR -> QrFormat.CODABAR
        Barcode.FORMAT_EAN_13 -> QrFormat.EAN_13
        Barcode.FORMAT_EAN_8 -> QrFormat.EAN_8
        Barcode.FORMAT_ITF -> QrFormat.ITF
        Barcode.FORMAT_UPC_A -> QrFormat.UPC_A
        Barcode.FORMAT_UPC_E -> QrFormat.UPC_E
        else -> QrFormat.UNKNOWN
    }

    fun buildOptions(formats: Set<QrFormat>): BarcodeScannerOptions {
        val mlKitFormats = formats
            .filter { it != QrFormat.UNKNOWN }
            .map(::toMlKitFormat)
            .distinct()

        return if (mlKitFormats.isEmpty()) {
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build()
        } else {
            val first = mlKitFormats.first()
            val rest = if (mlKitFormats.size > 1) {
                mlKitFormats.drop(1).toIntArray()
            } else {
                IntArray(0)
            }
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(first, *rest)
                .build()
        }
    }
}
