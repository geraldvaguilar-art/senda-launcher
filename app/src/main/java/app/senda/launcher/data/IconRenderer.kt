package app.senda.launcher.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.core.graphics.drawable.toBitmap
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Draws Senda's icon styles. Every app gets a glyph: the themed (monochrome) layer when the app
 * ships one, otherwise a glyph extracted from its normal icon by separating the drawing from its
 * background colour. So no icon is left as a blank or black blob.
 */
object IconRenderer {

    data class Colors(val glyph: Int, val background: Int, val accent: Int, val onAccent: Int, val text: Int)

    /**
     * Line drawings for an app: [known] describes it, [generic] stands for its category and [letter] is
     * the last resort. [app] is its package. When [forced], [known] was picked by the user and is used in every style.
     */
    data class Drawings(val known: String?, val generic: String?, val letter: String, val app: String, val forced: Boolean = false)

    fun render(icon: Drawable, size: Int, style: IconStyle, look: IconLook, colors: Colors, drawings: Drawings): Bitmap = when (style) {
        IconStyle.Line -> line(icon, size, look, colors, drawings)
        IconStyle.Senda -> senda(icon, size, colors.text, drawings)
        IconStyle.Outline -> outline(icon, size, look, colors.text, drawings)
        IconStyle.Grayscale -> grayscale(icon, size)
        IconStyle.Dot -> dot(size, colors.accent)
        IconStyle.Glyph -> compose(glyphOrDrawing(icon, size, drawings), size, null, colors.text, fill = 0.78f, squircle = false)
        IconStyle.Inverted -> {
            // With a chosen accent the themed circle already has that colour, so the inverse is a dark one.
            val swap = colors.background == colors.accent
            val circle = if (swap) colors.onAccent else colors.accent
            compose(glyphOrDrawing(icon, size, drawings), size, circle, if (swap) colors.accent else colors.onAccent, fill = 0.56f, squircle = false)
        }
        IconStyle.Squircle -> compose(glyphOrDrawing(icon, size, drawings), size, colors.background, colors.glyph, fill = 0.56f, squircle = true)
        else -> compose(glyphOrDrawing(icon, size, drawings), size, colors.background, colors.glyph, fill = 0.56f, squircle = false)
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

    // ---- Senda style ----

    private const val PINE = 0xFF0F3833.toInt()
    private const val CREAM = 0xFFF5EFE2.toInt()
    private const val ORANGE = 0xFFF59C62.toInt()

    /**
     * Senda's own drawings: cream with an orange detail. The other apps get the drawing of their own icon
     * in cream, or their initial when it gives nothing clear, always with an orange dot.
     */
    private fun senda(icon: Drawable, size: Int, text: Int, drawings: Drawings): Bitmap {
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.scale(size / 48f, size / 48f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = PINE
        canvas.drawCircle(24f, 24f, 24f, paint)
        // Light text means a dark wallpaper, where the green circle needs an edge.
        if (Color.red(text) + Color.green(text) + Color.blue(text) > 3 * 128) {
            paint.color = translucent(CREAM, 0.28f)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.2f
            canvas.drawCircle(24f, 24f, 23.4f, paint)
        }
        val glyph = drawings.known?.let { SendaGlyphs.glyphs[it] }
        if (glyph == null) {
            val eyes = mutableListOf<Hole>()
            glyphMask(icon, size)?.let { crisp(if (icon is AdaptiveIconDrawable) inCircle(it) else it, eyes) }?.takeIf { isDrawing(it) && !isBusy(it, 3.8f) }?.let {
                canvas.setMatrix(null)
                sendaOwn(canvas, it, size, eyes)
                return out
            }
            paint.style = Paint.Style.FILL
            paint.typeface = Typeface.DEFAULT_BOLD
            paint.textSize = 22f
            // Wide letters and emoji shrink to leave room for the dot.
            val width = paint.measureText(drawings.letter)
            if (width > 19f) paint.textSize = 22f * 19f / width
            val half = paint.measureText(drawings.letter) / 2
            paint.color = CREAM
            canvas.drawText(drawings.letter, 21.8f - half, 24f + 8f * paint.textSize / 22f, paint)
            paint.color = ORANGE
            canvas.drawCircle(21.8f + half + 4f, 24f + 8f * paint.textSize / 22f - 2.2f, 2.3f, paint)
            return out
        }
        canvas.translate(11.5f, 11.5f)
        canvas.scale(1.042f, 1.042f)
        paint.style = Paint.Style.STROKE
        paint.strokeJoin = Paint.Join.ROUND
        fun lines(data: String, color: Int) {
            if (data.isEmpty()) return
            paint.color = color
            parse(data).forEach { (path, _) -> canvas.drawPath(path, paint) }
        }
        if (drawings.known == "settings") {
            paint.strokeWidth = 4f
            lines(SendaGlyphs.GEAR_TEETH, CREAM)
        }
        paint.strokeWidth = 2.3f
        paint.strokeCap = Paint.Cap.ROUND
        lines(glyph.line, CREAM)
        lines(glyph.accent, ORANGE)
        paint.style = Paint.Style.FILL
        lines(glyph.fill, ORANGE)
        return out
    }

    /**
     * The drawing of an app's icon, made to look like Senda's: hairlines get thicker, wide shapes are
     * reduced to their contour and the rest stays solid. The dot sits in the lower right corner.
     * Shapes with [eyes] also stay solid, because without them a face is only a stain.
     */
    private fun sendaOwn(canvas: Canvas, mask: Bitmap, size: Int, eyes: List<Hole>) {
        val box = bounds(mask) ?: return
        val stroke = size * 0.05f
        val target = size * 0.53f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val dst = RectF()
        fun place(length: Float): Bitmap {
            val scale = length / maxOf(box.width(), box.height())
            val dw = box.width() * scale / 2
            val dh = box.height() * scale / 2
            dst.set(size / 2f - dw, size / 2f - dh, size / 2f + dw, size / 2f + dh)
            return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also { Canvas(it).drawBitmap(mask, box, dst, paint) }
        }
        fun around(radius: Float, action: (Float, Float) -> Unit) {
            for (step in 0 until 16) {
                val angle = step * Math.PI / 8
                action((radius * cos(angle)).toFloat(), (radius * sin(angle)).toFloat())
            }
        }
        // Drawings with a lot of detail have little room between their lines.
        val detailed = isBusy(mask, 2.8f)
        val grow = (stroke - thickness(mask) * target) / 2 * (if (detailed) 0.45f else 1f)
        val shape = place(if (grow > 0) target - 2 * grow else target)
        val layer = shape.copy(Bitmap.Config.ARGB_8888, true)
        val onLayer = Canvas(layer)
        if (grow > 0) {
            around(grow) { x, y -> onLayer.drawBitmap(shape, x, y, paint) }
            dst.inset(-grow, -grow)
        } else if (eyes.size in 1..4) {
            val scale = dst.width() / box.width()
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
            for (eye in eyes) {
                val x = dst.left + (eye.x - box.left) * scale
                val y = dst.top + (eye.y - box.top) * scale
                onLayer.drawCircle(x, y, maxOf(eye.radius * scale, size * 0.024f), paint)
            }
        } else if (!detailed) {
            // What is left after eating one stroke from every edge.
            val inside = shape.copy(Bitmap.Config.ARGB_8888, true)
            val onInside = Canvas(inside)
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            around(stroke * 0.95f) { x, y -> onInside.drawBitmap(shape, x, y, paint) }
            if (covered(inside) > covered(shape) * 0.45f) {
                paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
                onLayer.drawBitmap(inside, 0f, 0f, paint)
            }
        }
        val dot = size * 2.9f / 48
        val x = minOf(dst.right - dot * 0.4f, size * 0.78f)
        val y = minOf(dst.bottom - dot * 0.4f, size * 0.78f)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        onLayer.drawCircle(x, y, dot * 1.75f, paint)
        paint.xfermode = null
        paint.colorFilter = PorterDuffColorFilter(CREAM, PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(layer, 0f, 0f, paint)
        paint.colorFilter = null
        paint.color = ORANGE
        canvas.drawCircle(x, y, dot, paint)
    }

    /** A small round hole in a drawing. */
    private class Hole(val x: Float, val y: Float, val radius: Float)

    /** [mask] without its corners, so that drawings reaching the edge follow the circle they sit on. */
    private fun inCircle(mask: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(mask.width, mask.height, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val canvas = Canvas(out)
        canvas.drawCircle(mask.width / 2f, mask.height / 2f, mask.width / 2f, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(mask, 0f, 0f, paint)
        return out
    }

    private fun covered(mask: Bitmap): Int {
        val px = IntArray(mask.width * mask.height)
        mask.getPixels(px, 0, mask.width, 0, 0, mask.width, mask.height)
        return px.count { Color.alpha(it) > 127 }
    }

    /** How wide the lines of a drawing are on average, compared with its longest side. */
    private fun thickness(mask: Bitmap): Float {
        val box = bounds(mask) ?: return 0f
        val (rows, columns) = strokes(mask, box)
        val filled = covered(mask).coerceAtLeast(1).toFloat()
        return 1f / hypot(rows / filled, columns / filled).coerceAtLeast(0.001f) / maxOf(box.width(), box.height())
    }

    // ---- Line style ----

    private const val INK = 0xFF1B1A17.toInt()
    private const val PAPER = 0xF2FFFFFF.toInt()

    /** Line width of the drawings, which are 24 units wide. */
    private const val STROKE = 1.9f

    /** A circle with an outline drawing on it, in the app's own colour or in the theme's. */
    private fun line(icon: Drawable, size: Int, look: IconLook, colors: Colors, drawings: Drawings): Bitmap {
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val theme = look.color == IconColor.Theme
        val base = if (theme) colors.accent else softColor(icon.toBitmap(size, size, Bitmap.Config.ARGB_8888)) ?: givenColor(drawings)
        val circle: Int
        val ink: Int
        val paper: Int
        when (look.shade) {
            IconShade.Vivid -> { circle = base; ink = if (theme) shade(base, 0.85f, 0.24f) else INK; paper = PAPER }
            IconShade.Light -> { circle = shade(base, 0.14f, 1f); ink = shade(base, 0.85f, 0.32f); paper = Color.WHITE }
            IconShade.Dark -> { circle = shade(base, 0.6f, 0.2f); ink = shade(base, 0.45f, 1f); paper = translucent(ink, 0.22f) }
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = circle })
        drawing(canvas, icon, size, 0.54f, ink, paper, look.weight, drawings)
        return out
    }

    /** The same drawings in one colour and without a circle. */
    private fun outline(icon: Drawable, size: Int, look: IconLook, color: Int, drawings: Drawings): Bitmap {
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        drawing(Canvas(out), icon, size, 0.74f, color, if (look.filled) translucent(color, 0.38f) else null, look.weight, drawings)
        return out
    }

    /** Draws the app's line drawing, or one made from its icon, taking up [part] of the size. */
    private fun drawing(canvas: Canvas, icon: Drawable, size: Int, part: Float, ink: Int, paper: Int?, weight: IconWeight, drawings: Drawings) {
        val own = if (drawings.known == null) glyphMask(icon, size)?.let(::crisp)?.takeIf(::isDrawing)?.takeUnless { isBusy(it) } else null
        val id = drawings.known ?: drawings.generic
        val stroke = when (weight) {
            IconWeight.Thin -> 1.35f
            IconWeight.Normal -> STROKE
            IconWeight.Bold -> 2.6f
        }
        when {
            own != null -> drawOutlined(canvas, own, size, size * part, stroke, ink, paper)
            id != null -> drawGlyph(canvas, id, size, size * part, ink, paper, stroke)
            else -> drawOutlined(canvas, letterMask(drawings.letter, size), size, size * part, stroke, ink, paper)
        }
    }

    /** [color] with another lightness and at most the given saturation, so greys stay grey. */
    private fun shade(color: Int, saturation: Float, value: Float): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(color, hsv)
        hsv[1] = if (hsv[1] < 0.08f) hsv[1] else saturation
        hsv[2] = value
        return Color.HSVToColor(hsv)
    }

    private fun translucent(color: Int, alpha: Float) =
        Color.argb((255 * alpha).toInt(), Color.red(color), Color.green(color), Color.blue(color))

    /** Draws a line drawing centred in the icon. Closed shapes are filled with [fill] when given. */
    private fun drawGlyph(canvas: Canvas, id: String, size: Int, target: Float, ink: Int, fill: Int?, stroke: Float = STROKE) {
        val shapes = parse(LineGlyphs.paths.getValue(id))
        val all = RectF()
        val box = RectF()
        shapes.forEachIndexed { i, (path, _) ->
            @Suppress("DEPRECATION")
            path.computeBounds(box, true)
            // RectF.union skips straight lines, because their box has no width or no height.
            if (i == 0) all.set(box) else all.set(
                minOf(all.left, box.left), minOf(all.top, box.top),
                maxOf(all.right, box.right), maxOf(all.bottom, box.bottom),
            )
        }
        val scale = target / (maxOf(all.width(), all.height()) + stroke)
        canvas.save()
        canvas.translate(size / 2f, size / 2f)
        canvas.scale(scale, scale)
        canvas.translate(-all.centerX(), -all.centerY())
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        if (fill != null) {
            paint.color = fill
            shapes.forEach { (path, closed) -> if (closed) canvas.drawPath(path, paint) }
        }
        paint.color = ink
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = stroke
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
        shapes.forEach { (path, _) -> canvas.drawPath(path, paint) }
        canvas.restore()
    }

    /** Splits a drawing into its shapes, telling which ones are closed. */
    private fun parse(data: String): List<Pair<Path, Boolean>> {
        val shapes = mutableListOf<Pair<Path, Boolean>>()
        val tokens = data.split(' ')
        var i = 0
        fun next() = tokens[i++].toFloat()
        var path = Path()
        var x = 0f; var y = 0f; var startX = 0f; var startY = 0f
        var open = false
        fun finish() {
            if (open) shapes += path to (hypot(x - startX, y - startY) < 0.1f)
            open = false
        }
        while (i < tokens.size) {
            when (tokens[i++]) {
                "M" -> {
                    finish()
                    path = Path()
                    x = next(); y = next(); startX = x; startY = y
                    path.moveTo(x, y)
                    open = true
                }
                "L" -> { x = next(); y = next(); path.lineTo(x, y) }
                "C" -> {
                    val x1 = next(); val y1 = next(); val x2 = next(); val y2 = next()
                    x = next(); y = next()
                    path.cubicTo(x1, y1, x2, y2, x, y)
                }
                "Z" -> { path.close(); x = startX; y = startY }
            }
        }
        finish()
        return shapes
    }

    /** Gives a glyph taken from the app's icon the same look: its contour in [ink] and its inside in [paper]. */
    private fun drawOutlined(canvas: Canvas, mask: Bitmap, size: Int, target: Float, stroke: Float, ink: Int, paper: Int?) {
        val box = bounds(mask) ?: return
        val scale = target * 0.85f / maxOf(box.width(), box.height()).coerceAtLeast(1)
        val dw = box.width() * scale
        val dh = box.height() * scale
        val dst = RectF((size - dw) / 2f, (size - dh) / 2f, (size + dw) / 2f, (size + dh) / 2f)
        // Drawn apart, because cutting out the inside must not touch the circle behind.
        val layer = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val layerCanvas = Canvas(layer)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        paint.colorFilter = PorterDuffColorFilter(ink, PorterDuff.Mode.SRC_IN)
        val r = target * 0.067f * stroke / STROKE
        for (step in 0 until 16) {
            val angle = step * Math.PI / 8
            val moved = RectF(dst).apply { offset((r * cos(angle)).toFloat(), (r * sin(angle)).toFloat()) }
            layerCanvas.drawBitmap(mask, box, moved, paint)
        }
        paint.colorFilter = null
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
        layerCanvas.drawBitmap(mask, box, dst, paint)
        canvas.drawBitmap(layer, 0f, 0f, null)
        if (paper != null) {
            paint.xfermode = null
            paint.colorFilter = PorterDuffColorFilter(paper, PorterDuff.Mode.SRC_IN)
            canvas.drawBitmap(mask, box, dst, paint)
        }
    }

    /**
     * Drops what the outline would turn into a grey smudge: faint halos, half-transparent shades
     * and loose specks. Tiny holes are filled for the same reason.
     */
    private fun crisp(mask: Bitmap, holes: MutableList<Hole>? = null): Bitmap {
        val w = mask.width
        val h = mask.height
        val px = IntArray(w * h)
        mask.getPixels(px, 0, w, 0, 0, w, h)
        val top = px.maxOf { Color.alpha(it) }.coerceAtLeast(1)
        val alpha = IntArray(w * h) { i -> (255 * ((Color.alpha(px[i]) / top.toFloat() - 0.5f) / 0.2f).coerceIn(0f, 1f)).toInt() }
        val on = BooleanArray(w * h) { alpha[it] > 127 }
        val seen = BooleanArray(w * h)
        val queue = IntArray(w * h)
        val small = w * h / 400
        for (start in on.indices) {
            if (seen[start]) continue
            // Collects the patch of equal pixels around this one.
            val value = on[start]
            var count = 1
            var head = 0
            queue[0] = start
            seen[start] = true
            while (head < count) {
                val i = queue[head++]
                val x = i % w
                if (x > 0 && !seen[i - 1] && on[i - 1] == value) { seen[i - 1] = true; queue[count++] = i - 1 }
                if (x < w - 1 && !seen[i + 1] && on[i + 1] == value) { seen[i + 1] = true; queue[count++] = i + 1 }
                if (i >= w && !seen[i - w] && on[i - w] == value) { seen[i - w] = true; queue[count++] = i - w }
                if (i < w * (h - 1) && !seen[i + w] && on[i + w] == value) { seen[i + w] = true; queue[count++] = i + w }
            }
            if (holes != null && !value && count < small && count >= w * h / 1000) {
                var sumX = 0f
                var sumY = 0f
                for (n in 0 until count) { sumX += queue[n] % w; sumY += queue[n] / w }
                holes += Hole(sumX / count + 0.5f, sumY / count + 0.5f, sqrt(count / Math.PI.toFloat()))
            }
            if (count < small) for (n in 0 until count) alpha[queue[n]] = if (value) 0 else 255
        }
        for (i in px.indices) {
            // Soft edges stay only next to what was kept.
            val x = i % w
            val edge = alpha[i] > 127 || (x > 0 && alpha[i - 1] > 127) || (x < w - 1 && alpha[i + 1] > 127) ||
                (i >= w && alpha[i - w] > 127) || (i < w * (h - 1) && alpha[i + w] > 127)
            px[i] = Color.argb(if (edge) alpha[i] else 0, 255, 255, 255)
        }
        return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
    }

    /** Soft colours for the apps whose own icon is white, grey or black. */
    private val givenColors = intArrayOf(
        0xFF8FC7F2.toInt(), 0xFFF2B880.toInt(), 0xFF9BDDA6.toInt(), 0xFFF29D9D.toInt(), 0xFFC3ACF2.toInt(),
        0xFFF2D878.toInt(), 0xFF84DCCF.toInt(), 0xFFF2A3C7.toInt(), 0xFFA6B5F2.toInt(), 0xFFC6DD86.toInt(),
    )

    /** The colour people expect for the most common apps. */
    private val expectedColors = mapOf(
        "phone" to 2, "chat-phone" to 2, "message-square" to 0, "settings" to 8, "camera" to 1, "image" to 7,
        "calendar" to 3, "clock" to 4, "calculator" to 1, "mail" to 3, "contact" to 0, "folder" to 5,
        "youtube" to 3, "music" to 7, "map-pin" to 2, "notebook-pen" to 5, "globe" to 0, "play" to 6,
    )

    /** Always the same one for an app, so it does not change from one day to the next. */
    private fun givenColor(drawings: Drawings): Int =
        givenColors[expectedColors[drawings.known] ?: Math.floorMod(drawings.app.hashCode(), givenColors.size)]

    /** The most present vivid colour of an icon, softened, or null for icons without colour. */
    private fun softColor(src: Bitmap): Int? {
        val px = IntArray(src.width * src.height)
        src.getPixels(px, 0, src.width, 0, 0, src.width, src.height)
        val hsv = FloatArray(3)
        val weight = FloatArray(24)
        val sumHue = FloatArray(24)
        val sumSat = FloatArray(24)
        val sumValue = FloatArray(24)
        var visible = 0
        for (c in px) {
            if (Color.alpha(c) < 200) continue
            visible++
            Color.colorToHSV(c, hsv)
            if (hsv[1] < 0.25f || hsv[2] < 0.25f) continue
            val bin = (hsv[0] / 15f).toInt().coerceIn(0, 23)
            weight[bin] += 1f
            sumHue[bin] += hsv[0]
            sumSat[bin] += hsv[1]
            sumValue[bin] += hsv[2]
        }
        val best = weight.indices.maxByOrNull { weight[it] } ?: return null
        if (visible == 0 || weight[best] < visible * 0.06f) return null
        val saturation = (sumSat[best] / weight[best] * 0.66f).coerceIn(0.3f, 0.58f)
        val value = (0.5f + 0.48f * (sumValue[best] / weight[best])).coerceAtLeast(0.86f)
        return Color.HSVToColor(floatArrayOf(sumHue[best] / weight[best], saturation, value))
    }

    // ---- Glyphs taken from the app's icon ----

    /** The app's own glyph, or a line drawing when its icon gives nothing recognisable. */
    private fun glyphOrDrawing(icon: Drawable, size: Int, drawings: Drawings): Bitmap =
        (if (drawings.forced) null else glyphMask(icon, size)) ?: Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also {
            val drawing = drawings.known ?: drawings.generic ?: return letterMask(drawings.letter, size)
            drawGlyph(Canvas(it), drawing, size, size * 0.9f, Color.WHITE, null)
        }

    /** White glyph with alpha, the size of the icon, or null when it would be a plain blob. */
    private fun glyphMask(icon: Drawable, size: Int): Bitmap? {
        if (icon is AdaptiveIconDrawable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            icon.monochrome?.let { mono ->
                val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                val layer = mono.constantState?.newDrawable()?.mutate() ?: mono.mutate()
                val extra = size / 4
                layer.setBounds(-extra, -extra, size + extra, size + extra)
                layer.colorFilter = PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN)
                layer.draw(Canvas(out))
                if (isDrawing(out)) return out
            }
        }
        return extractGlyph(icon.toBitmap(size, size, Bitmap.Config.ARGB_8888)).takeIf(::isDrawing)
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
        dropStrays(out, w, h)
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    /**
     * Erases tiny marks that lie outside the drawing itself, such as a slogan under a logo. At this size they
     * are only a smudge, and they push the drawing off centre. Small parts inside the drawing are kept.
     */
    private fun dropStrays(px: IntArray, w: Int, h: Int) {
        val label = IntArray(w * h)
        val queue = IntArray(w * h)
        val areas = mutableListOf(0)
        val boxes = mutableListOf(Rect())
        for (start in px.indices) {
            if (label[start] != 0 || Color.alpha(px[start]) <= 40) continue
            val id = areas.size
            val box = Rect(w, h, 0, 0)
            var count = 1
            var head = 0
            queue[0] = start
            label[start] = id
            while (head < count) {
                val i = queue[head++]
                val x = i % w
                val y = i / w
                box.set(minOf(box.left, x), minOf(box.top, y), maxOf(box.right, x + 1), maxOf(box.bottom, y + 1))
                for (ny in maxOf(0, y - 1)..minOf(h - 1, y + 1)) for (nx in maxOf(0, x - 1)..minOf(w - 1, x + 1)) {
                    val n = ny * w + nx
                    if (label[n] == 0 && Color.alpha(px[n]) > 40) { label[n] = id; queue[count++] = n }
                }
            }
            areas += count
            boxes += box
        }
        val largest = areas.max()
        val main = Rect()
        for (id in 1 until areas.size) if (areas[id] >= largest * STRAY) main.union(boxes[id])
        for (i in px.indices) {
            val id = label[i]
            // Fainter pixels were not measured: outside the drawing they are leftovers too.
            if (id == 0 && !main.contains(i % w, i / w) || id != 0 && areas[id] < largest * STRAY && !Rect.intersects(main, boxes[id])) px[i] = 0
        }
    }

    /** Below this part of the largest shape, a shape is a small mark. */
    private const val STRAY = 0.08f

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

    private fun letterMask(letter: String, size: Int): Bitmap {
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = size * 0.8f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        Canvas(out).drawText(letter, size / 2f, size * 0.78f, paint)
        return out
    }

    /**
     * True for glyphs with small print or many loose pieces, which turn into a smudge when they
     * are outlined. Counts how many separate strokes an average row or column crosses.
     */
    private fun isBusy(mask: Bitmap, limit: Float = 3.2f): Boolean {
        val box = bounds(mask) ?: return true
        val (rows, columns) = strokes(mask, box)
        return rows > box.height() * limit || columns > box.width() * limit
    }

    /** How many separate strokes all the rows and all the columns cross. */
    private fun strokes(mask: Bitmap, box: Rect): Pair<Int, Int> {
        val w = box.width()
        val h = box.height()
        val px = IntArray(w * h)
        mask.getPixels(px, 0, w, box.left, box.top, w, h)
        fun on(x: Int, y: Int) = Color.alpha(px[y * w + x]) > 100
        var rows = 0
        for (y in 0 until h) for (x in 0 until w) if (on(x, y) && (x == 0 || !on(x - 1, y))) rows++
        var columns = 0
        for (x in 0 until w) for (y in 0 until h) if (on(x, y) && (y == 0 || !on(x, y - 1))) columns++
        return rows to columns
    }

    /** False for empty masks and for solid squares, rounded squares or circles, which say nothing. */
    private fun isDrawing(mask: Bitmap): Boolean {
        val box = bounds(mask) ?: return false
        val w = box.width()
        val h = box.height()
        if (w * h < mask.width * mask.height * 0.01f) return false
        val px = IntArray(w * h)
        mask.getPixels(px, 0, w, box.left, box.top, w, h)
        var filled = 0
        var ellipse = 0
        var ellipseFilled = 0
        for (y in 0 until h) for (x in 0 until w) {
            val on = Color.alpha(px[y * w + x]) > 100
            if (on) filled++
            val dx = (x + 0.5f) / w * 2 - 1
            val dy = (y + 0.5f) / h * 2 - 1
            if (dx * dx + dy * dy <= 1f) {
                ellipse++
                if (on) ellipseFilled++
            }
        }
        if (filled < w * h * 0.03f) return false
        val squarish = w < h * 1.3f && h < w * 1.3f
        return !(squarish && ellipseFilled > ellipse * 0.96f)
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
