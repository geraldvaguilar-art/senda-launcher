package app.senda.launcher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.sp
import java.time.LocalDateTime
import kotlin.math.PI
import kotlin.math.sin

/** Digits made of a single line, in a box 60 wide and 100 high. */
private val digitPaths: List<Path> by lazy {
    listOf(
        "M30 6C12 6 7 26 7 50S12 94 30 94 53 74 53 50 48 6 30 6Z",
        "M14 24L32 7V94",
        "M9 28C10 13 20 6 31 6 44 6 52 15 52 27 52 48 10 62 9 94H53",
        "M9 22C13 11 21 6 31 6 43 6 51 14 51 26 51 39 42 47 28 47 44 47 54 56 54 70 54 85 44 94 30 94 18 94 9 87 7 75",
        "M38 94V6L7 68H54",
        "M50 6H16L12 44C17 38 24 36 31 36 45 36 54 47 54 64 54 83 44 94 30 94 18 94 10 88 7 78",
        "M46 8C26 14 7 40 7 66 7 84 17 94 30 94 44 94 53 83 53 67 53 52 44 42 31 42 19 42 9 51 7 64",
        "M7 6H53C38 32 28 62 25 94",
        "M30 46C18 46 11 37 11 26 11 14 19 6 30 6S49 14 49 26 42 46 30 46ZM30 46C15 46 7 57 7 70 7 84 16 94 30 94S53 84 53 70 45 46 30 46Z",
        "M14 92C34 86 53 60 53 34 53 16 43 6 30 6 16 6 7 17 7 33 7 48 16 58 29 58 41 58 51 49 53 36",
    ).map { PathParser().parsePathString(it).toPath() }
}

private const val DIGIT = 0.92f
private const val ADVANCE = 70 * DIGIT
private const val HEIGHT = 180f
/** Size of one unit of the drawing. */
private const val UNIT = 0.8f

/**
 * Senda's own clock: the hour in the text colour and the minutes in the accent. Below, the path of
 * the day: a dot walks along it from midnight to midnight.
 */
@Composable
fun SendaClock(time: LocalDateTime, hours: String, minutes: String, main: Color, accent: Color, scale: Float) {
    val shadow = LocalTextStyle.current.shadow?.color ?: Color.Transparent
    val hoursEnd = 8f + hours.length * ADVANCE
    val minutesStart = hoursEnd + 31f
    val width = minutesStart + 2 * ADVANCE + 14f
    val done = (time.hour * 60 + time.minute) / 1440f
    val trail = remember(width, done) { trail(width, 0f, done) to trail(width, done, 1f) }
    // In sp, like the text of the other clocks, so it follows the chosen text size.
    val unit = with(LocalDensity.current) { (UNIT * scale).sp.toDp() }

    Canvas(Modifier.size(unit * width, unit * HEIGHT).semantics { contentDescription = "$hours:$minutes" }) {
        val px = size.width / width
        fun DrawScope.drawing(mainColor: Color, accentColor: Color, rest: Color) {
            digits(hours, 8f, mainColor)
            drawCircle(mainColor, 5.5f, Offset(hoursEnd + 11f, 40f))
            drawCircle(mainColor, 5.5f, Offset(hoursEnd + 11f, 72f))
            digits(minutes, minutesStart, accentColor)
            drawPath(trail.second, rest, style = Stroke(7f, cap = StrokeCap.Round))
            drawPath(trail.first, mainColor, style = Stroke(7f, cap = StrokeCap.Round))
            drawCircle(accentColor, 12f, trailPoint(width, done))
        }
        withTransform({ scale(px, px, Offset.Zero) }) {
            if (shadow != Color.Transparent) {
                // Same reason as the shadow of the text: light pictures behind it.
                val soft = shadow.copy(alpha = shadow.alpha * 0.4f)
                withTransform({ translate(0f, 2f) }) { drawing(soft, soft, soft.copy(alpha = soft.alpha * 0.4f)) }
            }
            drawing(main, accent, main.copy(alpha = main.alpha * 0.32f))
        }
    }
}

private fun DrawScope.digits(text: String, start: Float, color: Color) = text.forEachIndexed { i, char ->
    withTransform({
        translate(start + i * ADVANCE, 10f)
        scale(DIGIT, DIGIT, Offset.Zero)
    }) {
        drawPath(digitPaths[char.digitToInt()], color, style = Stroke(12f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private fun trailPoint(width: Float, part: Float) =
    Offset(12f + (width - 24f) * part, 150f - 17f * sin(3 * PI.toFloat() * part + 0.3f))

private fun trail(width: Float, from: Float, to: Float) = Path().apply {
    val steps = 60
    for (i in 0..steps) {
        val point = trailPoint(width, from + (to - from) * i / steps)
        if (i == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
    }
}
