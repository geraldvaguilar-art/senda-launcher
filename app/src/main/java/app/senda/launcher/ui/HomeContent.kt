package app.senda.launcher.ui

import android.text.format.DateFormat
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.senda.launcher.R
import app.senda.launcher.data.AppInfo
import app.senda.launcher.notifications.AppNotification
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeContent(
    favorites: List<AppInfo>,
    notifications: Map<String, AppNotification>,
    viewModel: LauncherViewModel,
    showDefaultBanner: Boolean,
    showNotificationBanner: Boolean,
    actions: SystemActions,
    onOpenAllApps: () -> Unit,
) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(60_000L - System.currentTimeMillis() % 60_000L + 50L)
        }
    }
    val locale = Locale.getDefault()
    val timeFormat = remember(locale) {
        DateTimeFormatter.ofPattern(if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm", locale)
    }
    val dateFormat = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM"), locale)
    }
    var settingsOpen by remember { mutableStateOf(false) }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .nestedScroll(rememberOverscrollSwipe(up = true, onSwipe = onOpenAllApps))
    ) {
        val minHeight = maxHeight
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = minHeight)
                    .padding(start = 20.dp, end = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Top: clock and date. Long-press opens Senda's own settings.
                Box(Modifier.padding(top = 28.dp, start = 8.dp)) {
                    Column(
                        Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .combinedClickable(
                                onClick = actions.openAlarms,
                                onLongClick = { settingsOpen = true },
                            )
                            .padding(8.dp)
                    ) {
                        Text(now.format(timeFormat), fontSize = 68.sp, fontWeight = FontWeight.Light, lineHeight = 72.sp)
                        Text(
                            now.format(dateFormat).replaceFirstChar { it.titlecase(locale) },
                            fontSize = 18.sp,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                    DropdownMenu(expanded = settingsOpen, onDismissRequest = { settingsOpen = false }) {
                        listOf(
                            R.string.settings_default_launcher to actions.openHomeSettings,
                            R.string.settings_notifications to actions.openNotificationAccess,
                            R.string.settings_wallpaper to actions.pickWallpaper,
                            R.string.settings_system to actions.openSystemSettings,
                        ).forEach { (label, action) ->
                            DropdownMenuItem(
                                text = { Text(stringResource(label)) },
                                onClick = {
                                    settingsOpen = false
                                    action()
                                },
                            )
                        }
                    }
                }

                // Bottom, within reach of the thumb: banners, favorites and the way to all apps.
                Column(Modifier.padding(top = 32.dp, bottom = 12.dp)) {
                    if (showDefaultBanner) {
                        Banner(
                            title = stringResource(R.string.banner_default_title),
                            action = stringResource(R.string.banner_default_action),
                            onAction = actions.requestDefaultLauncher,
                            onLater = viewModel::hideDefaultBanner,
                        )
                    }
                    if (showNotificationBanner) {
                        Banner(
                            title = stringResource(R.string.banner_notifications_title),
                            action = stringResource(R.string.banner_notifications_action),
                            onAction = actions.openNotificationAccess,
                            onLater = viewModel::hideNotificationBanner,
                        )
                    }

                    if (favorites.isEmpty()) {
                        Text(
                            stringResource(R.string.favorites_empty),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 16.dp),
                            fontSize = 16.sp,
                            color = Color.White.copy(alpha = 0.8f),
                        )
                    }
                    favorites.forEachIndexed { index, app ->
                        AppRow(
                            app = app,
                            notification = notifications[app.notificationKey],
                            place = RowPlace.Favorite(index, favorites.size),
                            viewModel = viewModel,
                            iconSize = 44.dp,
                            labelSize = 25.sp,
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = onOpenAllApps) {
                        Column {
                            Text(stringResource(R.string.all_apps), fontSize = 15.sp, color = Color.White)
                            Text(
                                stringResource(R.string.swipe_hint),
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.6f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Banner(title: String, action: String, onAction: () -> Unit, onLater: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp, end = 8.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f))
            .padding(start = 18.dp, end = 8.dp, top = 14.dp, bottom = 4.dp)
    ) {
        Text(title, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onLater) { Text(stringResource(R.string.banner_later)) }
            TextButton(onClick = onAction) { Text(action, fontWeight = FontWeight.Bold) }
        }
    }
}
