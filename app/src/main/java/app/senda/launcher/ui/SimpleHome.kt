package app.senda.launcher.ui

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.senda.launcher.R
import app.senda.launcher.data.AppInfo
import app.senda.launcher.data.FontChoice
import app.senda.launcher.data.IconLook
import app.senda.launcher.data.IconStyle
import app.senda.launcher.data.IconWeight
import app.senda.launcher.data.Settings
import app.senda.launcher.data.SimpleBackground
import app.senda.launcher.data.SimpleIcons
import app.senda.launcher.data.SimpleMode
import app.senda.launcher.data.TextColorChoice
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private class SimpleColors(val background: Color, val text: Color, val button: Color, val onButton: Color)

private val DarkColors = SimpleColors(Color(0xFF0B1F28), Color.White, Color(0xFFB5EE8E), Color(0xFF0C2420))
private val LightColors = SimpleColors(Color(0xFFF7F8F0), Color(0xFF101614), Color(0xFF123C3A), Color.White)
private val Yellow = Color(0xFFFFEB3B)

/** [list]: a page full of names, which needs a darker wallpaper than the home screen. */
private fun SimpleMode.colors(list: Boolean): SimpleColors = when (background) {
    SimpleBackground.Dark -> DarkColors
    SimpleBackground.Light -> LightColors
    SimpleBackground.Wallpaper ->
        SimpleColors(Color.Black.copy(alpha = if (list) maxOf(dimming, 0.7f) else dimming), Color.White, DarkColors.button, DarkColors.onButton)
    SimpleBackground.Contrast -> (if (yellow) Yellow else Color.White).let { SimpleColors(Color.Black, it, it, Color.Black) }
}

/** How long the clock has to be held to open the settings: too long to happen by accident. */
private const val HOLD_MS = 5000L
/** From here on a hint says that holding does something. */
private const val HOLD_HINT_MS = 1500L

/** Easy to read whatever the normal home screen looks like. The user's own settings stay as they are. */
fun Settings.forSimpleMode(light: Boolean, icons: SimpleIcons) = copy(
    font = FontChoice.Manrope,
    customFontPath = null,
    accentArgb = 0xFFB5EE8E,
    textColor = if (light) TextColorChoice.Dark else TextColorChoice.White,
    textScale = 1f,
    iconScale = 1f,
    iconStyle = when (icons) {
        SimpleIcons.Drawings -> IconStyle.Line
        SimpleIcons.Original -> IconStyle.Default
        // Senda's own icons look alike from afar: here each app keeps the one people know.
        SimpleIcons.Home -> when (iconStyle) {
            IconStyle.None, IconStyle.Dot, IconStyle.Senda -> IconStyle.Default
            else -> iconStyle
        }
    },
    iconLook = if (icons == SimpleIcons.Drawings) IconLook(weight = IconWeight.Bold) else iconLook,
)

private enum class SimplePage { Home, AllApps, Settings }

/** The whole launcher while the simple mode is on. */
@Composable
fun SimpleLauncher(viewModel: LauncherViewModel, settings: Settings) {
    val mode by viewModel.simple.collectAsStateWithLifecycle()
    val homePresses by viewModel.homePresses.collectAsStateWithLifecycle()
    var page by remember { mutableStateOf(SimplePage.Home) }
    LaunchedEffect(homePresses) { page = SimplePage.Home }
    BackHandler { page = SimplePage.Home }

    val inSettings = page == SimplePage.Settings
    val light = mode.background == SimpleBackground.Light && !inSettings
    val colors = if (inSettings) DarkColors else mode.colors(list = page == SimplePage.AllApps)
    LightSystemBars(light)
    SendaTheme(settings.forSimpleMode(light, mode.icons)) {
        // Only the wallpaper needs a shadow under the text, and very large system text would not fit.
        val density = LocalDensity.current
        CompositionLocalProvider(
            LocalDensity provides Density(density.density, density.fontScale.coerceIn(1f, 1.3f)),
            LocalContentColor provides colors.text,
            LocalTextStyle provides LocalTextStyle.current.let {
                if (mode.background == SimpleBackground.Wallpaper && !inSettings) it else it.copy(shadow = null)
            },
        ) {
            Box(Modifier.fillMaxSize().background(colors.background).safeDrawingPadding()) {
                when (page) {
                    SimplePage.Home -> SimpleHome(
                        mode, colors, viewModel,
                        onAllApps = { page = SimplePage.AllApps },
                        onSettings = { page = SimplePage.Settings },
                    )
                    SimplePage.AllApps -> SimpleAllApps(mode, colors, viewModel, onHome = { page = SimplePage.Home })
                    SimplePage.Settings -> SimpleModeScreen(viewModel, onClose = { page = SimplePage.Home })
                }
            }
        }
    }
}

/** Dark clock and battery at the top of the screen while the background is light. */
@Composable
fun LightSystemBars(light: Boolean) {
    val window = LocalActivity.current?.window ?: return
    DisposableEffect(window, light) {
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        bars.isAppearanceLightStatusBars = light
        bars.isAppearanceLightNavigationBars = light
        onDispose {
            bars.isAppearanceLightStatusBars = false
            bars.isAppearanceLightNavigationBars = false
        }
    }
}

@Composable
private fun SimpleHome(
    mode: SimpleMode,
    colors: SimpleColors,
    viewModel: LauncherViewModel,
    onAllApps: () -> Unit,
    onSettings: () -> Unit,
) {
    val apps by viewModel.simpleApps.collectAsStateWithLifecycle()
    val time by rememberCurrentTime()
    val now = LocalDateTime.ofInstant(Instant.ofEpochMilli(time), ZoneId.systemDefault())

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val big = apps.size <= 4
                val icon = (if (big) 68 else 54) * mode.textSize.factor
                val text = (if (big) 30 else 26) * mode.textSize.factor
                // Tall screens and few apps leave room: the rows grow to use part of it.
                val clock = clockHeight(maxWidth - 40.dp) + with(LocalDensity.current) { 38.sp.toDp() } + 46.dp
                val room = (maxHeight - clock) / apps.size.coerceAtLeast(1)
                val grow = (room / (icon + 16f).dp).coerceIn(1f, 1.15f)
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp)
                ) {
                    SimpleClock(now, onHold = onSettings)
                    Spacer(Modifier.size(14.dp))
                    apps.forEach { SimpleRow(it, viewModel, icon * grow, text * grow) }
                }
            }
            // Without this button and without apps there would be no way to open anything.
            if (mode.showAllApps || apps.isEmpty()) {
                BigButton(stringResource(R.string.all_apps), colors, onAllApps)
            }
        }
        if (!mode.locked) {
            IconButton(onClick = onSettings, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(52.dp)) {
                Icon(Icons.Filled.Settings, stringResource(R.string.simple_mode), Modifier.size(28.dp))
            }
        }
    }
}

/** Size of the clock's text: a share of the width, whatever the text size of the phone. */
private fun clockSize(width: Dp) = (width * 0.27f).coerceAtMost(104.dp)

private fun clockHeight(width: Dp) = clockSize(width) * 1.37f

/** True if the finger is still on the screen after that time. */
private suspend fun AwaitPointerEventScope.held(time: Long): Boolean = withTimeoutOrNull(time) {
    do {
        val event = awaitPointerEvent()
        // Keeps a trembling finger from scrolling the page instead.
        event.changes.forEach { it.consume() }
    } while (event.changes.any { it.pressed })
} == null

@Composable
private fun SimpleClock(now: LocalDateTime, onHold: () -> Unit) {
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val locale = Locale.getDefault()
    val is24h = DateFormat.is24HourFormat(context)
    val clock = remember(is24h, locale) { DateTimeFormatter.ofPattern(if (is24h) "HH:mm" else "h:mm", locale) }
    val half = remember(locale) { DateTimeFormatter.ofPattern("a", locale) }
    val date = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM"), locale)
    }
    var hint by remember { mutableStateOf(false) }
    val latestOnHold by rememberUpdatedState(onHold)
    val settingsLabel = stringResource(R.string.simple_mode)

    Column(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { onLongClick(settingsLabel) { latestOnHold(); true } }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    if (held(HOLD_HINT_MS)) {
                        hint = true
                        val done = held(HOLD_MS - HOLD_HINT_MS)
                        hint = false
                        if (done) {
                            haptics?.click()
                            latestOnHold()
                        }
                    }
                }
            }
    ) {
        BoxWithConstraints {
            val size = with(LocalDensity.current) { clockSize(maxWidth).toSp() }
            val text = LocalContentColor.current
            // The digits carry some space on their left, which at this size would show next to the date.
            Row(Modifier.offset(x = clockSize(maxWidth) * -0.05f)) {
                Text(
                    now.format(clock),
                    modifier = Modifier.alignByBaseline(),
                    style = TextStyle(fontSize = size, fontWeight = FontWeight.Bold, color = text, letterSpacing = (-0.03f * size.value).sp),
                    fontFamily = LocalTextStyle.current.fontFamily,
                    maxLines = 1,
                    softWrap = false,
                )
                if (!is24h) {
                    Text(
                        now.format(half),
                        modifier = Modifier.alignByBaseline().padding(start = 8.dp),
                        fontSize = size * 0.26f,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
        Text(
            if (hint) stringResource(R.string.simple_keep_holding)
            else now.format(date).replaceFirstChar { it.titlecase(locale) },
            modifier = Modifier.fillMaxWidth(),
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = 26.sp, stepSize = 1.sp),
        )
    }
}

@Composable
private fun SimpleRow(app: AppInfo, viewModel: LauncherViewModel, iconSize: Float, textSize: Float) {
    val haptics = LocalHaptics.current
    val settings = LocalSettings.current
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val pending = settings.showNotifications && notifications[app.notificationKey] != null
    val news = stringResource(R.string.simple_has_news)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(role = Role.Button) {
                haptics?.click()
                viewModel.launch(app)
            }
            .semantics { if (pending) stateDescription = news }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            AppIcon(app, viewModel, iconSize.dp)
            if (pending) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFD93025))
                )
            }
        }
        Spacer(Modifier.width(18.dp))
        Text(
            app.label,
            modifier = Modifier.weight(1f),
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = textSize.sp, stepSize = 1.sp),
        )
    }
}

@Composable
private fun SimpleAllApps(mode: SimpleMode, colors: SimpleColors, viewModel: LauncherViewModel, onHome: () -> Unit) {
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 16.dp),
        ) {
            item {
                Text(
                    stringResource(R.string.all_apps),
                    modifier = Modifier.padding(bottom = 10.dp).semantics { heading() },
                    fontSize = 32.sp,
                    lineHeight = 38.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            items(apps, key = { it.key }) { SimpleRow(it, viewModel, 58 * mode.textSize.factor, 27 * mode.textSize.factor) }
        }
        BigButton(stringResource(R.string.simple_go_home), colors, onHome)
    }
}

@Composable
private fun BigButton(text: String, colors: SimpleColors, onClick: () -> Unit) {
    val haptics = LocalHaptics.current
    Box(
        Modifier
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 14.dp)
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(colors.button)
            .clickable(role = Role.Button) {
                haptics?.click()
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            fontSize = 28.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.Bold,
            color = colors.onButton,
            textAlign = TextAlign.Center,
            style = LocalTextStyle.current.copy(shadow = null),
        )
    }
}
