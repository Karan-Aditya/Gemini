package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

object ImageCompressHelper {
    suspend fun compressUriToDataUri(context: Context, uri: Uri, maxDimension: Int = 280): String? =
        withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

                val longest = max(bounds.outWidth, bounds.outHeight)
                var sampleSize = 1
                while (longest / sampleSize > maxDimension * 2) {
                    sampleSize *= 2
                }

                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = resolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                } ?: return@withContext null

                val scale = maxDimension.toFloat() / max(decoded.width, decoded.height).toFloat()
                val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
                val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
                val scaled = if (scale < 1f) {
                    Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                        if (it != decoded) decoded.recycle()
                    }
                } else {
                    decoded
                }

                val out = ByteArrayOutputStream()
                var quality = 70
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                while (out.size() > 28_000 && quality > 35) {
                    out.reset()
                    quality -= 10
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                }
                scaled.recycle()

                val base64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                val dataUri = "data:image/jpeg;base64,$base64"
                if (dataUri.length <= 42_000) dataUri else null
            } catch (_: Exception) {
                null
            }
        }
}
