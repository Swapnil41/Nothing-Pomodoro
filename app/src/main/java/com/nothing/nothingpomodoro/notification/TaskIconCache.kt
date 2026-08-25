package com.nothing.nothingpomodoro.notification

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import coil.ImageLoader
import coil.decode.SvgDecoder
import coil.request.ImageRequest
import kotlinx.coroutines.runBlocking

internal object TaskIconCache {
    @Volatile private var lastSvg: String? = null
    @Volatile private var lastBitmap: Bitmap? = null

    fun bitmapFor(context: Context, svg: String?): Bitmap? {
        if (svg.isNullOrBlank()) {
            lastSvg = null
            lastBitmap = null
            return null
        }
        if (svg == lastSvg) return lastBitmap
        val size = (28f * context.resources.displayMetrics.density).toInt().coerceAtLeast(48)
        val bitmap = try {
            val loader = ImageLoader.Builder(context).components { add(SvgDecoder.Factory()) }.build()
            val result = runBlocking {
                loader.execute(
                    ImageRequest.Builder(context)
                        .data(svg.toByteArray(Charsets.UTF_8))
                        .size(size)
                        .allowHardware(false)
                        .build()
                )
            }
            val drawable = result.drawable ?: return null
            Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also { out ->
                val canvas = Canvas(out)
                drawable.setBounds(0, 0, size, size)
                drawable.draw(canvas)
            }
        } catch (_: Exception) {
            null
        }
        lastSvg = svg
        lastBitmap = bitmap
        return bitmap
    }
}
