package app.senda.launcher.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build

/** Draws "themed" icons: the app's glyph in one colour on a round tinted badge. */
object IconRenderer {
    fun themed(icon: Drawable, size: Int, glyphColor: Int, backgroundColor: Int): Bitmap? {
        if (icon !is AdaptiveIconDrawable) return null
        val glyph: Drawable = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) icon.monochrome else null)
            ?: icon.foreground
            ?: return null
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val circle = Path().apply { addCircle(size / 2f, size / 2f, size / 2f, Path.Direction.CW) }
        canvas.drawPath(circle, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = backgroundColor })
        canvas.save()
        canvas.clipPath(circle)
        // Adaptive layers are 108dp with the visible part in the middle 72dp.
        val extra = size / 4
        val layer = glyph.mutate()
        layer.setBounds(-extra, -extra, size + extra, size + extra)
        layer.colorFilter = PorterDuffColorFilter(glyphColor, PorterDuff.Mode.SRC_IN)
        layer.draw(canvas)
        canvas.restore()
        return bitmap
    }
}
