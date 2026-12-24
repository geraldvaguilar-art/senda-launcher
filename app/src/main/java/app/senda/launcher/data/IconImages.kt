package app.senda.launcher.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import java.io.File
import kotlin.math.roundToInt

/** Turns a picture of the user into an app icon. */
object IconImages {
    private const val SIZE = 192

    /** Saves the centre of the picture as an icon. Photos are cut in a circle; drawings with a transparent corner are kept. */
    fun save(context: Context, uri: Uri, file: File): Boolean = runCatching {
        val src = read(context, uri) ?: return false
        val side = minOf(src.width, src.height)
        val left = (src.width - side) / 2
        val top = (src.height - side) / 2
        val scale = SIZE / side.toFloat()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            shader = BitmapShader(src, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                setLocalMatrix(Matrix().apply {
                    setTranslate(-left.toFloat(), -top.toFloat())
                    postScale(scale, scale)
                })
            }
        }
        val out = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        if (Color.alpha(src.getPixel(left, top)) < 255) {
            canvas.drawRect(0f, 0f, SIZE.toFloat(), SIZE.toFloat(), paint)
        } else {
            canvas.drawCircle(SIZE / 2f, SIZE / 2f, SIZE / 2f, paint)
        }
        file.outputStream().use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }.getOrDefault(false)

    private fun read(context: Context, uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val scale = SIZE * 2f / minOf(info.size.width, info.size.height)
                if (scale < 1f) {
                    decoder.setTargetSize(
                        (info.size.width * scale).roundToInt().coerceAtLeast(1),
                        (info.size.height * scale).roundToInt().coerceAtLeast(1),
                    )
                }
            }
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val options = BitmapFactory.Options().apply {
            inSampleSize = 1
            while (minOf(bounds.outWidth, bounds.outHeight) / (inSampleSize * 2) >= SIZE) inSampleSize *= 2
        }
        return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
    }
}
