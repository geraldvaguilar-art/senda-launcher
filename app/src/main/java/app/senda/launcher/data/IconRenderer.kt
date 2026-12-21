package app.senda.launcher.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.core.graphics.drawable.toBitmap
import kotlin.math.sqrt

/**
 * Draws Senda's icon styles. Every app gets a glyph: the themed (monochrome) layer when the app
 * ships one, otherwise a glyph extracted from its normal icon by separating the drawing from its
 * background colour. So no icon is left as a blank or black blob.
 */
object IconRenderer {

    data class Colors(val glyph: Int, val background: Int, val accent: Int, val onAccent: Int, val text: Int)

    fun render(icon: Drawable, size: Int, style: IconStyle, colors: Colors): Bitmap = when (style) {
        IconStyle.Grayscale -> grayscale(icon, size)
        IconStyle.Dot -> dot(size, colors.accent)
        IconStyle.Glyph -> compose(glyphMask(icon, size), size, null, colors.text, fill = 0.78f, squircle = false)
        IconStyle.Inverted -> compose(glyphMask(icon, size), size, colors.accent, colors.onAccent, fill = 0.56f, squircle = false)
        IconStyle.Squircle -> compose(glyphMask(icon, size), size, colors.background, colors.glyph, fill = 0.56f, squircle = true)
        else -> compose(glyphMask(icon, size), size, colors.background, colors.glyph, fill = 0.56f, squircle = false)
    }

    private fun grayscale(icon: Drawable, size: Int): Bitmap {
        val src = icon.toBitmap(size, size, Bitmap.Config.ARGB_8888)
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
        }
        Canvas(out).drawBitmap(src, 0f, 0f, paint)
        return out
    }

    private fun dot(size: Int, color: Int): Bitmap {
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        Canvas(out).drawCircle(size / 2f, size / 2f, size * 0.16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
        return out
    }

    /** White glyph with alpha, the size of the icon. */
    private fun glyphMask(icon: Drawable, size: Int): Bitmap {
        if (icon is AdaptiveIconDrawable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            icon.monochrome?.let { mono ->
                val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                val layer = mono.constantState?.newDrawable()?.mutate() ?: mono.mutate()
                val extra = size / 4
                layer.setBounds(-extra, -extra, size + extra, size + extra)
                layer.colorFilter = PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN)
                layer.draw(Canvas(out))
                if (coverage(out) > 0.01f) return out
            }
        }
        return extractGlyph(icon.toBitmap(size, size, Bitmap.Config.ARGB_8888))
    }

    /** Separates the drawing of a coloured icon from its background colour. */
    private fun extractGlyph(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)

        // Background colour: what is found just inside the edges of the shape.
        val samples = listOf(0.5f to 0.1f, 0.1f to 0.5f, 0.9f to 0.5f, 0.5f to 0.9f, 0.2f to 0.2f, 0.8f to 0.2f, 0.2f to 0.8f, 0.8f to 0.8f)
            .map { (x, y) -> px[(y * (h - 1)).toInt() * w + (x * (w - 1)).toInt()] }
        val opaque = samples.filter { Color.alpha(it) > 200 }
        val out = IntArray(w * h)

        if (opaque.size >= 5) {
            val bg = mostCommon(opaque)
            for (i in px.indices) {
                val a = Color.alpha(px[i])
                if (a == 0) continue
                val d = distance(px[i], bg)
                val strength = ((d - 25f) / 70f).coerceIn(0f, 1f)
                out[i] = Color.argb((a * strength).toInt(), 255, 255, 255)
            }
        } else {
            // Transparent background: keep the shape, and cut out the main colour inside it when
            // that leaves a recognisable drawing.
            val solid = px.filter { Color.alpha(it) > 200 }
            val main = if (solid.isNotEmpty()) mostCommon(solid.filterIndexed { i, _ -> i % 7 == 0 }.ifEmpty { solid }) else 0
            var inner = 0
            val cut = IntArray(w * h)
            for (i in px.indices) {
                val a = Color.alpha(px[i])
                if (a == 0) continue
                val strength = ((distance(px[i], main) - 25f) / 70f).coerceIn(0f, 1f)
                if (strength > 0.5f) inner++
                cut[i] = Color.argb((a * strength).toInt(), 255, 255, 255)
            }
            val shapePixels = solid.size.coerceAtLeast(1)
            val useCut = inner > shapePixels * 0.08f && inner < shapePixels * 0.7f
            for (i in px.indices) {
                out[i] = if (useCut) cut[i] else Color.argb(Color.alpha(px[i]), 255, 255, 255)
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun compose(mask: Bitmap, size: Int, background: Int?, glyph: Int, fill: Float, squircle: Boolean): Bitmap {
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        if (background != null) {
            paint.color = background
            if (squircle) {
                canvas.drawRoundRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), size * 0.3f, size * 0.3f, paint)
            } else {
                canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
            }
        }
        // Fit the glyph's bounding box in the middle so every app looks the same size.
        val box = bounds(mask) ?: return out
        val target = size * fill
        val scale = target / maxOf(box.width(), box.height()).coerceAtLeast(1)
        val dw = box.width() * scale
        val dh = box.height() * scale
        val dst = RectF((size - dw) / 2f, (size - dh) / 2f, (size + dw) / 2f, (size + dh) / 2f)
        val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = PorterDuffColorFilter(glyph, PorterDuff.Mode.SRC_IN)
        }
        canvas.drawBitmap(mask, box, dst, glyphPaint)
        return out
    }

    private fun bounds(mask: Bitmap): Rect? {
        val w = mask.width
        val h = mask.height
        val px = IntArray(w * h)
        mask.getPixels(px, 0, w, 0, 0, w, h)
        var l = w; var t = h; var r = -1; var b = -1
        for (y in 0 until h) for (x in 0 until w) {
            if (Color.alpha(px[y * w + x]) > 40) {
                if (x < l) l = x
                if (x > r) r = x
                if (y < t) t = y
                if (y > b) b = y
            }
        }
        return if (r < l || b < t) null else Rect(l, t, r + 1, b + 1)
    }

    private fun coverage(mask: Bitmap): Float {
        val px = IntArray(mask.width * mask.height)
        mask.getPixels(px, 0, mask.width, 0, 0, mask.width, mask.height)
        return px.count { Color.alpha(it) > 40 }.toFloat() / px.size
    }

    private fun distance(a: Int, b: Int): Float {
        val dr = (Color.red(a) - Color.red(b)).toFloat()
        val dg = (Color.green(a) - Color.green(b)).toFloat()
        val db = (Color.blue(a) - Color.blue(b)).toFloat()
        return sqrt(dr * dr + dg * dg + db * db)
    }

    /** Most frequent colour, after grouping similar shades. */
    private fun mostCommon(colors: List<Int>): Int {
        val groups = colors.groupBy { (Color.red(it) / 24) * 10000 + (Color.green(it) / 24) * 100 + Color.blue(it) / 24 }
        return groups.maxByOrNull { it.value.size }!!.value.first()
    }
}
