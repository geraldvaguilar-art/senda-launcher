package app.senda.launcher.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import app.senda.launcher.data.CalendarEvent
import app.senda.launcher.data.ClockStyle
import app.senda.launcher.notifications.MediaInfo
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The time drawn in one of Senda's clock designs. [scale] shrinks it for previews. */
@Composable
fun ClockText(style: ClockStyle, time: LocalDateTime, modifier: Modifier = Modifier, scale: Float = 1f) {
    val context = LocalContext.current
    val is24h = remember { DateFormat.is24HourFormat(context) }
    val hours = time.format(DateTimeFormatter.ofPattern(if (is24h) "HH" else "h"))
    val minutes = time.format(DateTimeFormatter.ofPattern("mm"))
    val accent = MaterialTheme.colorScheme.primary
    val color = LocalContentColor.current
    fun size(value: Int): TextUnit = (value * scale).sp

    when (style) {
        ClockStyle.Classic -> Text(
            "$hours:$minutes", modifier, fontSize = size(72), fontWeight = FontWeight.Light, lineHeight = size(78),
        )

        ClockStyle.Bold -> Text(
            "$hours:$minutes", modifier, fontSize = size(78), fontWeight = FontWeight.Bold,
            letterSpacing = (-3 * scale).sp, lineHeight = size(82),
        )

        ClockStyle.Stacked -> Column(modifier) {
            Text(hours.padStart(2, '0'), fontSize = size(68), fontWeight = FontWeight.Bold, lineHeight = size(64))
            Text(minutes, fontSize = size(68), fontWeight = FontWeight.Bold, lineHeight = size(64), color = accent)
        }

        ClockStyle.Outline -> Text(
            "$hours:$minutes", modifier, fontSize = size(76), fontWeight = FontWeight.Bold, lineHeight = size(80),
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
            modifier, fontSize = size(74), lineHeight = size(80),
        )

        ClockStyle.Airy -> Text(
            "$hours $minutes", modifier, fontSize = size(60), fontWeight = FontWeight.Light,
            letterSpacing = (8 * scale).sp, lineHeight = size(66),
        )

        ClockStyle.DayName -> Column(modifier) {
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
            modifier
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
            "$hours:$minutes", modifier, fontSize = size(100), fontWeight = FontWeight.Light,
            letterSpacing = (-2 * scale).sp, lineHeight = size(104),
        )

        ClockStyle.DateFirst -> Column(modifier) {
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

        ClockStyle.Split -> Row(modifier, verticalAlignment = Alignment.CenterVertically) {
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
            "$hours:$minutes", modifier, fontSize = size(42), fontWeight = FontWeight.Medium, lineHeight = size(46),
        )

        ClockStyle.Hidden -> Unit
    }
}

@Composable
fun rememberBatteryLevel(): Int {
    val context = LocalContext.current
    var level by remember { mutableIntStateOf(-1) }
    DisposableEffect(context) {
        fun read(intent: Intent?) {
            val l = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val s = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            if (l >= 0 && s > 0) level = l * 100 / s
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) = read(intent)
        }
        read(
            ContextCompat.registerReceiver(
                context, receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        )
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    return level
}

/** Clock, date line, next event and the music card at the top of the home screen. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeHeader(
    now: LocalDateTime,
    event: CalendarEvent?,
    media: MediaInfo?,
    viewModel: LauncherViewModel,
    actions: SystemActions,
    onLongPress: () -> Unit,
) {
    val settings = LocalSettings.current
    val haptics = LocalHaptics.current
    val locale = Locale.getDefault()
    val dateFormat = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEdMMM"), locale)
    }
    val battery = if (settings.showBattery) rememberBatteryLevel() else -1
    val dim = LocalContentColor.current.copy(alpha = 0.85f)

    Column(Modifier.padding(top = 20.dp)) {
        if (settings.clockStyle != ClockStyle.Hidden) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .combinedClickable(
                        onClick = actions.openAlarms,
                        onLongClick = {
                            haptics?.click()
                            onLongPress()
                        },
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                ClockText(settings.clockStyle, now)
            }
        }

        val dateLine = buildList {
            if (settings.showDate) add(now.format(dateFormat).replaceFirstChar { it.titlecase(locale) })
            if (battery >= 0) add("$battery%")
        }
        if (dateLine.isNotEmpty()) {
            Text(
                dateLine.joinToString("   "),
                modifier = Modifier
                    .padding(start = 8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { viewModel.openCalendar() }
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = dim,
            )
        }

        if (settings.showNextEvent && event != null) {
            Row(
                Modifier
                    .padding(start = 8.dp, top = 4.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { viewModel.openCalendar() }
                    .padding(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Event, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(6.dp))
                Text(
                    event.title + " · " + eventTime(event, locale),
                    fontSize = 14.sp,
                    color = dim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (settings.showMusic && media != null) {
            MusicCard(media, viewModel)
        }
    }
}

private fun eventTime(event: CalendarEvent, locale: Locale): String {
    val zone = ZoneId.systemDefault()
    val start = LocalDateTime.ofInstant(Instant.ofEpochMilli(event.begin), zone)
    val today = LocalDate.now(zone)
    val day = when (start.toLocalDate()) {
        today -> ""
        today.plusDays(1) -> if (locale.language == "es") "mañana " else "tomorrow "
        else -> start.format(DateTimeFormatter.ofPattern("EEE ", locale))
    }
    return if (event.allDay) day.trim().ifEmpty { if (locale.language == "es") "hoy" else "today" }
    else day + start.format(DateTimeFormatter.ofPattern("HH:mm", locale))
}

@Composable
private fun MusicCard(media: MediaInfo, viewModel: LauncherViewModel) {
    val haptics = LocalHaptics.current
    val art = remember(media.art) { media.art?.asImageBitmap() }
    Row(
        Modifier
            .padding(top = 16.dp, end = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.Black.copy(alpha = 0.22f))
            .clickable { viewModel.mediaOpen() }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            if (art != null) {
                Image(art, null, Modifier.size(54.dp), contentScale = ContentScale.Crop)
            } else {
                Icon(Icons.Filled.MusicNote, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(media.title, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (media.artist.isNotEmpty()) {
                Text(
                    media.artist, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = LocalContentColor.current.copy(alpha = 0.7f),
                )
            }
        }
        val tint = LocalContentColor.current
        IconButton(onClick = { haptics?.tick(); viewModel.mediaPrevious() }) {
            Icon(Icons.Filled.SkipPrevious, null, tint = tint)
        }
        IconButton(onClick = { haptics?.click(); viewModel.mediaPlayPause() }) {
            Icon(if (media.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, null, tint = tint)
        }
        IconButton(onClick = { haptics?.tick(); viewModel.mediaNext() }) {
            Icon(Icons.Filled.SkipNext, null, tint = tint)
        }
    }
}
