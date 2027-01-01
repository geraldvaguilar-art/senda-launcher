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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import app.senda.launcher.R
import app.senda.launcher.data.CalendarEvent
import app.senda.launcher.data.ClockStyle
import app.senda.launcher.notifications.MediaInfo
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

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
    val context = LocalContext.current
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
            if (settings.showDate && !settings.clockStyle.includesDate) add(now.format(dateFormat).replaceFirstChar { it.titlecase(locale) })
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
                    event.title + " · " + eventTime(event, locale, DateFormat.is24HourFormat(context)),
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

private fun eventTime(event: CalendarEvent, locale: Locale, is24h: Boolean): String {
    val zone = ZoneId.systemDefault()
    val start = LocalDateTime.ofInstant(Instant.ofEpochMilli(event.begin), zone)
    val today = LocalDate.now(zone)
    val day = when (start.toLocalDate()) {
        today -> ""
        today.plusDays(1) -> if (locale.language == "es") "mañana " else "tomorrow "
        else -> start.format(DateTimeFormatter.ofPattern("EEE ", locale))
    }
    return if (event.allDay) day.trim().ifEmpty { if (locale.language == "es") "hoy" else "today" }
    else day + start.format(DateTimeFormatter.ofPattern(if (is24h) "HH:mm" else "h:mm a", locale))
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
            .clickable(onClickLabel = stringResource(R.string.media_open)) { haptics?.click(); viewModel.mediaOpen() }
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
            Icon(Icons.Filled.SkipPrevious, stringResource(R.string.media_previous), tint = tint)
        }
        IconButton(onClick = { haptics?.click(); viewModel.mediaPlayPause() }) {
            Icon(if (media.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, stringResource(if (media.isPlaying) R.string.media_pause else R.string.media_play), tint = tint)
        }
        IconButton(onClick = { haptics?.tick(); viewModel.mediaNext() }) {
            Icon(Icons.Filled.SkipNext, stringResource(R.string.media_next), tint = tint)
        }
    }
}
