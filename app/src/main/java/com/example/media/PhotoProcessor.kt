package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

object PhotoProcessor {
    private const val MAX_EDGE_PX = 960
    private const val MAX_BASE64_CHARS = 380_000

    private val bitmapCache = object : LruCache<String, Bitmap>(24 * 1024) { // ~24 MB
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    fun createCameraCaptureUri(context: Context): Uri {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    suspend fun compressUriToBase64(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            var sampleSize = 1
            val maxDim = max(bounds.outWidth, bounds.outHeight)
            while (maxDim / sampleSize > MAX_EDGE_PX * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val decoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@runCatching null

            val scaled = scaleDownIfNeeded(decoded, MAX_EDGE_PX)
            if (scaled !== decoded) decoded.recycle()

            val base64 = encodeJpegUnderBudget(scaled)
            scaled.recycle()
            base64
        }.getOrNull()
    }

    suspend fun decodeUriThumbnail(context: Context, uri: Uri, maxEdge: Int = 420): Bitmap? =
        withContext(Dispatchers.IO) {
            val cacheKey = "uri_${uri}_$maxEdge"
            bitmapCache.get(cacheKey)?.let { if (!it.isRecycled) return@withContext it }
            runCatching {
                val resolver = context.contentResolver
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

                var sampleSize = 1
                val maxDim = max(bounds.outWidth, bounds.outHeight)
                while (maxDim / sampleSize > maxEdge * 2) sampleSize *= 2

                val decoded = resolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(
                        it,
                        null,
                        BitmapFactory.Options().apply {
                            inSampleSize = sampleSize
                            inPreferredConfig = Bitmap.Config.RGB_565
                        }
                    )
                } ?: return@runCatching null

                val scaled = scaleDownIfNeeded(decoded, maxEdge)
                if (scaled !== decoded) decoded.recycle()
                bitmapCache.put(cacheKey, scaled)
                scaled
            }.getOrNull()
        }

    fun decodeBase64Bitmap(cacheId: String, base64: String): Bitmap? {
        if (base64.isBlank()) return null
        val key = "b64_$cacheId"
        bitmapCache.get(key)?.let { if (!it.isRecycled) return it }
        return runCatching {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            if (bmp != null) bitmapCache.put(key, bmp)
            bmp
        }.getOrNull()
    }

    private fun scaleDownIfNeeded(source: Bitmap, maxEdge: Int): Bitmap {
        val w = source.width
        val h = source.height
        val longest = max(w, h)
        if (longest <= maxEdge) return source
        val ratio = maxEdge.toFloat() / longest.toFloat()
        val targetW = (w * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (h * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }

    private fun encodeJpegUnderBudget(bitmap: Bitmap): String? {
        val qualities = listOf(76, 62, 48, 36)
        for (q in qualities) {
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, q, out)
            val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            if (encoded.length <= MAX_BASE64_CHARS) {
                return encoded
            }
        }
        return null
    }
}
