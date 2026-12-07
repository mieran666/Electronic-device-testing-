package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class CompressedDeviceImage(
    val bitmap: Bitmap,
    val savedFilePath: String,
    val compressedBytesCount: Int,
)

class ImageCompressor(private val context: Context) {

    suspend fun prepareFromUri(uri: Uri): CompressedDeviceImage = withContext(Dispatchers.IO) {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Unable to read selected image.")

        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        prepareFromBytes(rawBytes, orientation)
    }

    suspend fun prepareFromFile(file: File): CompressedDeviceImage = withContext(Dispatchers.IO) {
        val orientation = runCatching {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        val rawBytes = file.readBytes()
        prepareFromBytes(rawBytes, orientation)
    }

    private suspend fun prepareFromBytes(
        rawBytes: ByteArray,
        exifOrientation: Int,
    ): CompressedDeviceImage = withContext(Dispatchers.Default) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)

        val maxEdge = 1280
        var inSampleSize = 1
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxDim / inSampleSize > maxEdge * 2) {
            inSampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOptions)
            ?: throw IllegalStateException("Failed to decode device photo.")

        val oriented = applyExifRotation(decoded, exifOrientation)
        if (oriented !== decoded) {
            decoded.recycle()
        }

        val scaled = scaleDownIfNeeded(oriented, maxEdge)
        if (scaled !== oriented) {
            oriented.recycle()
        }

        val jpegStream = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 82, jpegStream)
        val compressedBytes = jpegStream.toByteArray()

        val scansDir = File(context.filesDir, "device_scans").apply { mkdirs() }
        val outFile = File(scansDir, "scan_${UUID.randomUUID()}.jpg")
        withContext(Dispatchers.IO) {
            FileOutputStream(outFile).use { fos ->
                fos.write(compressedBytes)
            }
        }

        // Re-decode compact JPEG bitmap for Gemini inline multimodal payload (<20MB, ~150-350KB)
        val payloadBitmap = BitmapFactory.decodeByteArray(compressedBytes, 0, compressedBytes.size)
            ?: scaled

        CompressedDeviceImage(
            bitmap = payloadBitmap,
            savedFilePath = outFile.absolutePath,
            compressedBytesCount = compressedBytes.size,
        )
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxEdge: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val longest = maxOf(w, h)
        if (longest <= maxEdge) return bitmap

        val ratio = maxEdge.toFloat() / longest.toFloat()
        val targetW = (w * ratio).toInt().coerceAtLeast(1)
        val targetH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun applyExifRotation(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return bitmap

        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
