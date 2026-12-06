package com.antigravity.driftclock.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import android.util.LruCache
import java.io.InputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Loads album artwork from MediaSession content/file URIs. No network access is
 * attempted; a player that only exposes an HTTPS artwork URL simply falls back
 * to its notification bitmap.
 */
object ArtworkLoader {
    private const val TAG = "DriftClockArtwork"
    private const val DEFAULT_MAX_PX = 1024

    private val cache = object : LruCache<String, Bitmap>(24 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            (value.byteCount / 1024).coerceAtLeast(1)
    }

    fun loadBest(context: Context, uris: List<String>, maxPx: Int = DEFAULT_MAX_PX): Bitmap? {
        var best: Bitmap? = null
        for (raw in uris) {
            val bitmap = cachedOrDecode(context, raw, maxPx) ?: continue
            if (best == null || bitmap.width * bitmap.height > best.width * best.height) {
                best = bitmap
            }
        }
        return best
    }

    private fun cachedOrDecode(context: Context, raw: String, maxPx: Int): Bitmap? {
        cache.get(raw)?.let { return it }
        val uri = runCatching { Uri.parse(raw) }.getOrNull() ?: return null
        if (uri.scheme != "content" && uri.scheme != "file") return null
        return try {
            decodeSampled(context, uri, maxPx)?.also { cache.put(raw, it) }
        } catch (error: SecurityException) {
            Log.w(TAG, "The media app did not grant access to its artwork URI", error)
            null
        } catch (error: RuntimeException) {
            Log.w(TAG, "Could not decode album artwork", error)
            null
        } catch (error: OutOfMemoryError) {
            Log.w(TAG, "Album artwork was too large to decode", error)
            null
        }
    }

    private fun decodeSampled(context: Context, uri: Uri, maxPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openStream(context, uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxPx) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = openStream(context, uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        } ?: return null

        val largest = max(decoded.width, decoded.height)
        if (largest <= maxPx) return decoded
        val scale = maxPx.toFloat() / largest
        val width = (decoded.width * scale).roundToInt().coerceAtLeast(1)
        val height = (decoded.height * scale).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(decoded, width, height, true)
        if (scaled !== decoded) decoded.recycle()
        return scaled
    }

    private fun openStream(context: Context, uri: Uri): InputStream? =
        context.contentResolver.openInputStream(uri)
}
