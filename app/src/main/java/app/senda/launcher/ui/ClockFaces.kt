package app.senda.launcher.ui

import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.senda.launcher.R
import app.senda.launcher.data.ClockColor
import app.senda.launcher.data.ClockStyle
import app.senda.launcher.data.ClockTone
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The time drawn in one of Senda's clock designs. [scale] shrinks it for previews. */
@Composable
fun ClockText(style: ClockStyle, time: LocalDateTime, modifier: Modifier = Modifier, scale: Float = 1f) {
    val context = LocalContext.current
    val is24h = remember { DateFormat.is24HourFormat(context) }
    val hours = time.format(DateTimeFormatter.ofPattern(if (is24h) "HH" else "h"))
    val minutes = time.format(DateTimeFormatter.ofPattern("mm"))
    val settings = LocalSettings.current
    val accent = MaterialTheme.colorScheme.primary
    val color = if (settings.clockColor == ClockColor.Theme) accent else LocalContentColor.current
    // Second colour of the two-tone clocks: the theme colour, or a pale version of it when the
    // whole clock is already painted with the theme.
    val second = if (settings.clockColor == ClockColor.Theme) lerp(accent, Color.White, 0.6f) else accent
    fun toned(text: String, startIndex: Int = 0) = toneText(text, settings.clockTone, second, color, startIndex)
    fun size(value: Int): TextUnit = (value * scale).sp

    CompositionLocalProvider(LocalContentColor provides color) {
    Box(modifier.shrinkToFit()) {
    when (style) {
        ClockStyle.Senda -> SendaClock(time, hours, minutes, color, second, scale)

        ClockStyle.Puffy -> PuffyText(listOf(hours.padStart(2, '0') + minutes), settings.clockTone, accent, color, 98, scale)

        ClockStyle.PuffyStacked -> PuffyText(listOf(hours.padStart(2, '0'), minutes), settings.clockTone, accent, color, 112, scale)

        ClockStyle.Bubble -> BubbleText(hours + minutes, accent, settings.clockTone, 104, scale, BubbleFamily)

        ClockStyle.BubbleStacked -> Column {
            BubbleText(hours.padStart(2, '0'), accent, settings.clockTone, 100, scale, ChunkyFamily)
            BubbleText(minutes, accent, settings.clockTone, 100, scale, ChunkyFamily, startIndex = 2)
        }

        ClockStyle.Neon -> Text(
            "$hours:$minutes", fontSize = size(80), fontWeight = FontWeight.Light, lineHeight = size(86),
            color = lerp(accent, Color.White, 0.65f),
            style = LocalTextStyle.current.copy(shadow = Shadow(accent, Offset.Zero, 28f * scale + 4f)),
        )

        ClockStyle.Ring -> RingClock(time, hours, minutes, accent, scale)

        ClockStyle.Words -> {
            val (first, second) = timeInWords(time, Locale.getDefault())
            Column {
                Text(first, fontSize = size(38), fontWeight = FontWeight.Light, lineHeight = size(42))
                Text(second, fontSize = size(38), fontWeight = FontWeight.Bold, lineHeight = size(42), color = accent)
            }
        }

        ClockStyle.Classic -> Text(
            toned("$hours:$minutes"), fontSize = size(72), fontWeight = FontWeight.Light, lineHeight = size(78),
        )

        ClockStyle.Bold -> Text(
            toned("$hours:$minutes"), fontSize = size(78), fontWeight = FontWeight.Bold,
            letterSpacing = (-3 * scale).sp, lineHeight = size(82),
        )

        ClockStyle.Stacked -> Column {
            Text(hours.padStart(2, '0'), fontSize = size(68), fontWeight = FontWeight.Bold, lineHeight = size(64))
            Text(minutes, fontSize = size(68), fontWeight = FontWeight.Bold, lineHeight = size(64), color = accent)
        }

        ClockStyle.Outline -> Text(
            toned("$hours:$minutes"), fontSize = size(76), fontWeight = FontWeight.Bold, lineHeight = size(80),
            style = LocalTextStyle.current.copy(
                drawStyle = Stroke(width = with(LocalDensity.current) { (2.5f * scale).dp.toPx() }),
                shadow = null,
            ),
        )

        ClockStyle.Duo -> Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = accent, fontWeight = FontWeight.Bold)) { append(hours) }
                withStyle(SpanStyle(color = color, fontWeight = FontWeight.Light)) { append(minutes) }
            },
            fontSize = size(74), lineHeight = size(80),
        )

        ClockStyle.Airy -> Text(
            toned("$hours $minutes"), fontSize = size(60), fontWeight = FontWeight.Light,
            letterSpacing = (8 * scale).sp, lineHeight = size(66),
        )

        ClockStyle.DayName -> Column {
            Text(
                time.format(DateTimeFormatter.ofPattern("EEE", Locale.getDefault())).trimEnd('.').uppercase(),
                fontSize = size(76), fontWeight = FontWeight.Light, letterSpacing = (10 * scale).sp, lineHeight = size(80),
            )
            Text(
                "$hours:$minutes   " + time.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())).uppercase(),
                fontSize = size(16), fontWeight = FontWeight.Medium, letterSpacing = (4 * scale).sp,
                modifier = Modifier.padding(start = (4 * scale).dp),
            )
        }

        ClockStyle.Pill -> Box(
            Modifier
                .clip(RoundedCornerShape(percent = 50))
                .background(accent)
                .padding(horizontal = (22 * scale).dp, vertical = (6 * scale).dp)
        ) {
            Text(
                "$hours:$minutes", fontSize = size(52), fontWeight = FontWeight.Bold, lineHeight = size(58),
                color = MaterialTheme.colorScheme.onPrimary,
                style = LocalTextStyle.current.copy(shadow = null),
            )
        }

        ClockStyle.Thin -> Text(
            toned("$hours:$minutes"), fontSize = size(100), fontWeight = FontWeight.Light,
            letterSpacing = (-2 * scale).sp, lineHeight = size(104),
        )

        ClockStyle.DateFirst -> Column {
            Text(
                time.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())).trimEnd('.'),
                fontSize = size(58), fontWeight = FontWeight.Bold, lineHeight = size(62),
            )
            Text(
                time.format(DateTimeFormatter.ofPattern("EEEE", Locale.getDefault())).replaceFirstChar { it.uppercase() } +
                    " · $hours:$minutes",
                fontSize = size(22), fontWeight = FontWeight.Light, color = accent,
            )
        }

        ClockStyle.Split -> Row(verticalAlignment = Alignment.CenterVertically) {
            Text(hours, fontSize = size(70), fontWeight = FontWeight.Bold, lineHeight = size(74))
            Box(
                Modifier
                    .padding(horizontal = (10 * scale).dp)
                    .width((4 * scale).dp)
                    .height((58 * scale).dp)
                    .clip(RoundedCornerShape(50))
                    .background(accent)
            )
            Text(minutes, fontSize = size(70), fontWeight = FontWeight.Light, lineHeight = size(74))
        }

        ClockStyle.Compact -> Text(
            toned("$hours:$minutes"), fontSize = size(42), fontWeight = FontWeight.Medium, lineHeight = size(46),
        )

        ClockStyle.Poster -> Text(toned("$hours:$minutes"), Modifier.tight(108, scale), style = face(PosterFamily, 108, scale))

        ClockStyle.PosterStacked -> Column {
            Text(toned(hours.padStart(2, '0')), Modifier.tight(100, scale), style = face(PosterFamily, 100, scale))
            Text(toned(minutes, startIndex = 2), Modifier.tight(100, scale), style = face(PosterFamily, 100, scale))
        }

        ClockStyle.Elegant -> Text(toned("$hours:$minutes"), Modifier.tight(84, scale), style = face(ElegantFamily, 84, scale))

        ClockStyle.Feather -> Text(toned("$hours:$minutes"), Modifier.tight(88, scale), style = face(FeatherFamily, 88, scale))

        ClockStyle.FeatherStacked -> Column {
            Text(toned(hours.padStart(2, '0')), Modifier.tight(84, scale, above = 0.86f), style = face(FeatherFamily, 84, scale))
            Text(toned(minutes, startIndex = 2), Modifier.tight(84, scale, above = 0.86f), style = face(FeatherFamily, 84, scale))
        }

        ClockStyle.Marquee -> Text(toned("$hours:$minutes"), Modifier.tight(78, scale), style = face(MarqueeFamily, 78, scale))

        ClockStyle.Blocks -> Text(toned("$hours:$minutes"), Modifier.tight(68, scale), style = face(BlocksFamily, 68, scale))

        ClockStyle.Groovy -> Text(toned("$hours:$minutes"), Modifier.tight(78, scale), style = face(GroovyFamily, 78, scale))

        ClockStyle.Digital -> Text(toned("$hours:$minutes"), Modifier.tight(62, scale), style = face(DigitalFamily, 62, scale, FontWeight.Bold))

        ClockStyle.Pixel -> Text(toned("$hours:$minutes"), Modifier.tight(80, scale), style = face(PixelFamily, 80, scale, FontWeight.Bold))

        ClockStyle.Notebook -> Text(toned("$hours:$minutes"), Modifier.tight(100, scale), style = face(NotebookFamily, 100, scale, FontWeight.Bold))

        // Big hours with the minutes raised next to them.
        ClockStyle.Raised -> Row(verticalAlignment = Alignment.Top) {
            Text(toned(hours), Modifier.tight(116, scale), style = face(PosterFamily, 116, scale))
            Text(
                minutes,
                Modifier.padding(start = (6 * scale).dp).tight(52, scale),
                style = face(PosterFamily, 52, scale),
                color = if (settings.clockTone == ClockTone.Hours) color else second,
            )
        }

        // Every digit one step lower than the one before.
        ClockStyle.Steps -> Row {
            (hours.padStart(2, '0') + minutes).forEachIndexed { i, digit ->
                Text(
                    toneText(digit.toString(), settings.clockTone, second, color, startIndex = i),
                    Modifier.padding(top = (i * 12 * scale).dp, end = (2 * scale).dp).tight(72, scale),
                    style = face(MarqueeFamily, 72, scale),
                )
            }
        }

        // One tile per digit.
        ClockStyle.Tiles -> Row(horizontalArrangement = Arrangement.spacedBy((5 * scale).dp)) {
            (hours.padStart(2, '0') + minutes).forEachIndexed { i, digit ->
                val solid = settings.clockTone == ClockTone.Solid ||
                    (settings.clockTone == ClockTone.Alternate && i % 2 == 0) ||
                    (settings.clockTone == ClockTone.Hours && i < 2)
                if (i == 2) Spacer(Modifier.width((5 * scale).dp))
                Box(
                    Modifier
                        .size(width = (50 * scale).dp, height = (68 * scale).dp)
                        .clip(RoundedCornerShape((14 * scale).dp))
                        .background(if (solid) accent else MaterialTheme.colorScheme.onPrimary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        digit.toString(),
                        style = face(PosterFamily, 56, scale).copy(shadow = null),
                        color = if (solid) MaterialTheme.colorScheme.onPrimary else accent,
                    )
                }
            }
        }

        ClockStyle.DayScript -> DayClock(time, "$hours:$minutes", face(ScriptFamily, 62, scale), Modifier.tight(62, scale, 1.0f, 0.42f), second, scale, capital = true)

        ClockStyle.DayNote -> DayClock(time, "$hours:$minutes", face(NotebookFamily, 92, scale, FontWeight.Bold), Modifier.tight(92, scale, 0.72f, 0.26f), second, scale, capital = false)

        ClockStyle.DayPoster -> DayClock(time, "$hours:$minutes", face(BlocksFamily, 62, scale), Modifier.tight(62, scale, 0.95f, 0.14f), second, scale, capital = true)

        ClockStyle.Hidden -> Unit
    }
    }
    }
}

private val PosterFamily = FontFamily(Font(R.font.bebas_neue_400))
private val ElegantFamily = FontFamily(Font(R.font.abril_fatface_400))
private val FeatherFamily = FontFamily(Font(R.font.poiret_one_400))
private val MarqueeFamily = FontFamily(Font(R.font.righteous_400))
private val BlocksFamily = FontFamily(Font(R.font.bungee_400))
private val GroovyFamily = FontFamily(Font(R.font.shrikhand_400))
private val DigitalFamily = FontFamily(Font(R.font.orbitron_700, FontWeight.Bold))
private val PixelFamily = FontFamily(Font(R.font.pixelify_700, FontWeight.Bold))
private val NotebookFamily = FontFamily(Font(R.font.caveat_700, FontWeight.Bold))
private val ScriptFamily = FontFamily(Font(R.font.pacifico_400))

/** Clocks that already show the date, so the line below them does not repeat it. */
val ClockStyle.includesDate: Boolean
    get() = when (this) {
        ClockStyle.DayName, ClockStyle.DateFirst, ClockStyle.DayScript, ClockStyle.DayNote, ClockStyle.DayPoster -> true
        else -> false
    }

/**
 * Reserves room by the baseline instead of by the font's own line box, which varies a lot between
 * fonts. That keeps stacked digits together and the date at the same distance in every design.
 */
private fun Modifier.tight(size: Int, scale: Float, above: Float = 0.74f, below: Float = 0.08f) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val em = (size * scale).sp.toPx()
    val top = (above * em).toInt()
    layout(placeable.width, top + (below * em).toInt()) { placeable.place(0, top - placeable[FirstBaseline]) }
}

@Composable
private fun face(family: FontFamily, size: Int, scale: Float, weight: FontWeight = FontWeight.Normal): TextStyle =
    LocalTextStyle.current.copy(
        fontFamily = family,
        fontWeight = weight,
        fontSize = (size * scale).sp,
        lineHeight = TextUnit.Unspecified,
        letterSpacing = 0.sp,
    )

/** Colours the digits following [tone]. [startIndex] is the position of the first one in the clock. */
private fun toneText(text: String, tone: ClockTone, second: Color, main: Color, startIndex: Int = 0): AnnotatedString =
    buildAnnotatedString {
        val firstPart = text.indexOfFirst { !it.isDigit() }.let { if (it < 0) 2 else it }
        var digit = startIndex
        text.forEachIndexed { i, char ->
            val useSecond = when (tone) {
                ClockTone.Solid -> false
                ClockTone.Alternate -> char.isDigit() && digit % 2 == 0
                ClockTone.Hours -> startIndex + i < firstPart
            }
            if (char.isDigit()) digit++
            withStyle(SpanStyle(color = if (useSecond) second else main)) { append(char) }
        }
    }

/** The short name of the day as the protagonist, with the time and date in a small line. */
@Composable
private fun DayClock(time: LocalDateTime, clock: String, style: TextStyle, dayModifier: Modifier, second: Color, scale: Float, capital: Boolean) {
    val locale = Locale.getDefault()
    val day = time.format(DateTimeFormatter.ofPattern("EEE", locale)).trimEnd('.')
    Column {
        Text(if (capital) day.replaceFirstChar { it.titlecase(locale) } else day, dayModifier, style = style)
        Row {
            Text(clock, fontSize = (19 * scale).sp, fontWeight = FontWeight.Bold, color = second)
            Text(
                "  ·  " + time.format(DateTimeFormatter.ofPattern("d MMM", locale)).trimEnd('.'),
                fontSize = (19 * scale).sp,
            )
        }
    }
}

/** Scales the clock down, keeping its proportions, when it is wider or taller than the space it has. */
private fun Modifier.shrinkToFit() = layout { measurable, constraints ->
    val placeable = measurable.measure(Constraints())
    var fit = 1f
    if (constraints.hasBoundedWidth) fit = minOf(fit, constraints.maxWidth / placeable.width.coerceAtLeast(1).toFloat())
    if (constraints.hasBoundedHeight) fit = minOf(fit, constraints.maxHeight / placeable.height.coerceAtLeast(1).toFloat())
    layout((placeable.width * fit).toInt(), (placeable.height * fit).toInt()) {
        placeable.placeWithLayer(0, 0) {
            scaleX = fit
            scaleY = fit
            transformOrigin = TransformOrigin(0f, 0f)
        }
    }
}

private val PuffyFamily = FontFamily(Font(R.font.modak_digits))

/**
 * Very fat digits that fit into each other: each pair overlaps and the digit on top keeps a clear
 * channel around it, so the wallpaper shows between them.
 */
@Composable
private fun PuffyText(lines: List<String>, tone: ClockTone, accent: Color, main: Color, size: Int, scale: Float) {
    val measurer = rememberTextMeasurer()
    val pale = lerp(accent, Color.White, 0.7f)
    val stacked = lines.size > 1

    class Digit(val layout: TextLayoutResult, val x: Float, val baseline: Float, val color: Color, val onTop: Boolean)

    val density = LocalDensity.current
    // In dp: this clock keeps its size when the text of the lists is made smaller.
    val em = with(density) { (size * scale).dp.toPx() }
    val style = TextStyle(fontFamily = PuffyFamily, fontSize = with(density) { em.toSp() })
    val digits = remember(lines, tone, accent, main, em) {
        lines.flatMapIndexed { row, line ->
            var x = 0.04f * em
            line.mapIndexed { place, char ->
                val layout = measurer.measure(char.toString(), style)
                val strong = when (tone) {
                    ClockTone.Solid -> null
                    ClockTone.Alternate -> (place + row) % 2 == 0
                    ClockTone.Hours -> if (stacked) row == 0 else place < 2
                }
                val digit = Digit(
                    layout = layout,
                    x = x,
                    baseline = (0.69f + row * 0.7f) * em,
                    color = if (strong == null) main else if (strong) accent else pale,
                    onTop = place % 2 == 1,
                )
                // Hours and minutes are two tight pairs.
                x += layout.size.width - (if (place % 2 == 0) 0.115f else 0f) * em
                digit
            }
        }
    }
    val width = digits.maxOf { it.x + it.layout.size.width } + 0.02f * em
    val height = (0.74f + (lines.size - 1) * 0.7f) * em
    val shadow = Shadow(Color.Black.copy(alpha = 0.4f), Offset(0f, 0.012f * em), 0.03f * em)
    Canvas(
        with(density) { Modifier.size(width.toDp(), height.toDp()) }
            // The channels are erased from this layer only, not from what is behind the clock.
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    ) {
        digits.sortedBy { it.onTop }.forEach { digit ->
            val at = Offset(digit.x, digit.baseline - digit.layout.firstBaseline)
            if (digit.onTop) {
                drawText(
                    digit.layout, Color.Black, at,
                    drawStyle = Stroke(width = 0.05f * em, join = StrokeJoin.Round),
                    blendMode = BlendMode.Clear,
                )
            }
            // Fill has to be explicit: on Android the text keeps the stroke of the previous call.
            drawText(digit.layout, digit.color, at, shadow = shadow, drawStyle = Fill)
        }
    }
}

private val BubbleFamily = FontFamily(Font(R.font.fredoka_700, FontWeight.Bold))
private val ChunkyFamily = FontFamily(Font(R.font.baloo_800, FontWeight.ExtraBold))

/**
 * Round, chunky digits with a darker copy behind them, which gives them a soft 3D look.
 * Both shades come from the theme colour.
 */
@Composable
private fun BubbleText(
    text: String,
    base: Color,
    tone: ClockTone,
    size: Int,
    scale: Float,
    family: FontFamily,
    startIndex: Int = 0,
) {
    val pale = lerp(base, Color.White, 0.5f)
    val style = TextStyle(
        fontFamily = family,
        fontWeight = if (family == ChunkyFamily) FontWeight.ExtraBold else FontWeight.Bold,
        fontSize = (size * scale).sp,
        letterSpacing = (-0.06f * size * scale).sp,
    )
    Box {
        Text(
            text,
            Modifier.offset(x = (3 * scale).dp, y = (5 * scale).dp).tight(size, scale),
            style = style.copy(color = lerp(base, Color.Black, 0.45f)),
        )
        // The time has no colon here, so the first two digits of "2048" are the hours.
        val hourDigits = if (startIndex == 0) (text.length - 2).coerceAtLeast(if (text.length == 2) 2 else 1) else 0
        Text(
            buildAnnotatedString {
                text.forEachIndexed { i, char ->
                    val strong = when (tone) {
                        ClockTone.Solid -> false
                        ClockTone.Alternate -> i % 2 == 0
                        ClockTone.Hours -> i < hourDigits
                    }
                    withStyle(SpanStyle(color = if (strong) base else pale)) { append(char) }
                }
            },
            Modifier.tight(size, scale),
            style = style,
        )
    }
}

@Composable
private fun RingClock(time: LocalDateTime, hours: String, minutes: String, accent: Color, scale: Float) {
    val track = LocalContentColor.current.copy(alpha = 0.2f)
    val sweep = (time.minute * 60 + time.second) / 3600f * 360f
    Box(Modifier.size((150 * scale).dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val stroke = 8.dp.toPx() * scale
            val inset = stroke / 2
            val arcSize = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
            drawArc(accent, -90f, sweep.coerceAtLeast(2f), false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$hours:$minutes", fontSize = (36 * scale).sp, fontWeight = FontWeight.Medium, lineHeight = (40 * scale).sp)
            Text(
                time.format(DateTimeFormatter.ofPattern("EEE d", Locale.getDefault())).uppercase(),
                fontSize = (11 * scale).sp, letterSpacing = (2 * scale).sp,
                color = LocalContentColor.current.copy(alpha = 0.7f),
            )
        }
    }
}

private val unitsEs = listOf(
    "cero", "uno", "dos", "tres", "cuatro", "cinco", "seis", "siete", "ocho", "nueve", "diez",
    "once", "doce", "trece", "catorce", "quince", "dieciséis", "diecisiete", "dieciocho", "diecinueve", "veinte",
    "veintiuno", "veintidós", "veintitrés", "veinticuatro", "veinticinco", "veintiséis", "veintisiete", "veintiocho", "veintinueve",
)
private val tensEs = mapOf(3 to "treinta", 4 to "cuarenta", 5 to "cincuenta")
private val unitsEn = listOf(
    "o'clock", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven", "twelve",
    "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen",
)
private val tensEn = mapOf(2 to "twenty", 3 to "thirty", 4 to "forty", 5 to "fifty")

private fun numberEs(n: Int): String =
    if (n < 30) unitsEs[n] else tensEs.getValue(n / 10) + if (n % 10 == 0) "" else " y " + unitsEs[n % 10]

private fun numberEn(n: Int): String =
    if (n < 20) unitsEn[n] else tensEn.getValue(n / 10) + if (n % 10 == 0) "" else "-" + unitsEn[n % 10]

/** "Son las once / cincuenta y uno" or "eleven / fifty-one". */
fun timeInWords(time: LocalDateTime, locale: Locale): Pair<String, String> {
    val h12 = (time.hour % 12).let { if (it == 0) 12 else it }
    return if (locale.language == "es") {
        val hour = if (h12 == 1) "Es la una" else "Son las " + numberEs(h12)
        val minute = when (time.minute) {
            0 -> "en punto"
            15 -> "y cuarto"
            30 -> "y media"
            else -> "y " + numberEs(time.minute)
        }
        hour to minute
    } else {
        numberEn(h12).replaceFirstChar { it.uppercase() } to
            if (time.minute == 0) "o'clock" else if (time.minute < 10) "oh " + numberEn(time.minute) else numberEn(time.minute)
    }
}
