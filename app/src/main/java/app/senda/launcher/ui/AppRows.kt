package app.senda.launcher.ui

import android.widget.Toast
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.senda.launcher.R
import app.senda.launcher.data.AppInfo
import app.senda.launcher.data.AppShortcut
import app.senda.launcher.data.LabelWeight
import app.senda.launcher.notifications.AppNotification
import kotlinx.coroutines.launch

/** Where a row is shown: favorites get reorder actions, the A–Z list gets "pin". */
sealed interface RowPlace {
    data class Favorite(val index: Int, val count: Int) : RowPlace
    data class AllApps(val isFavorite: Boolean) : RowPlace
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppRow(
    app: AppInfo,
    notification: AppNotification?,
    place: RowPlace,
    viewModel: LauncherViewModel,
    iconSize: Dp,
    labelSize: TextUnit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHaptics.current
    val settings = LocalSettings.current
    val context = LocalContext.current
    var menuOpen by remember { mutableStateOf(false) }
    var shortcuts by remember { mutableStateOf(emptyList<AppShortcut>()) }
    val scope = rememberCoroutineScope()

    Box(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .combinedClickable(
                    onClick = { viewModel.launch(app) },
                    onLongClick = {
                        haptics?.click()
                        // Read before opening: items that appear later would move the ones under the finger.
                        scope.launch {
                            shortcuts = viewModel.shortcuts(app)
                            menuOpen = true
                        }
                    },
                )
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (settings.showIcons) {
                AppIcon(app, viewModel, iconSize)
                Spacer(Modifier.width(23.dp))
            }
            Column(Modifier.weight(1f)) {
                val age = if (notification != null && settings.showNotifications) notificationAge(notification.postTime) else null
                Text(
                    if (age == null) app.label else app.label + " · " + age,
                    fontSize = labelSize,
                    fontWeight = settings.labelWeight.toFontWeight(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (notification != null && settings.showNotifications) {
                    NotificationLine(
                        notification = notification,
                        large = place is RowPlace.Favorite,
                        onClick = { viewModel.openNotification(app, notification) },
                    )
                }
            }
        }

        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            shortcuts.forEach { shortcut ->
                DropdownMenuItem(
                    text = { Text(shortcut.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = {
                        if (shortcut.icon != null) Image(shortcut.icon, null, Modifier.size(28.dp))
                    },
                    onClick = {
                        menuOpen = false
                        viewModel.openShortcut(app, shortcut.info)
                    },
                )
            }
            if (shortcuts.isNotEmpty()) HorizontalDivider()
            val actions = buildList<Pair<Int, () -> Unit>> {
                when (place) {
                    is RowPlace.Favorite -> {
                        if (place.index > 0) add(R.string.move_up to { viewModel.moveFavorite(app, -1) })
                        if (place.index < place.count - 1) add(R.string.move_down to { viewModel.moveFavorite(app, 1) })
                        add(R.string.remove_favorite to { viewModel.removeFavorite(app) })
                    }

                    is RowPlace.AllApps -> {
                        if (place.isFavorite) add(R.string.remove_favorite to { viewModel.removeFavorite(app) })
                        else add(R.string.add_favorite to { viewModel.addFavorite(app) })
                    }
                }
                if (notification != null) add(R.string.dismiss_notification to { viewModel.dismissNotification(notification) })
                add(R.string.edit_app to { viewModel.startEditing(app) })
                add(R.string.hide_app to {
                    viewModel.setHidden(app, true)
                    Toast.makeText(context, R.string.hide_app_done, Toast.LENGTH_LONG).show()
                })
                add(R.string.app_info to { viewModel.showAppInfo(app) })
                if (app.isMainProfile) add(R.string.uninstall to { viewModel.uninstall(app) })
            }
            actions.forEach { (label, action) ->
                DropdownMenuItem(
                    text = { Text(stringResource(label)) },
                    onClick = {
                        menuOpen = false
                        action()
                    },
                )
            }
        }
    }
}

/** How long ago a notification arrived, refreshed every minute: "now", "5m", "2h", "3d". */
@Composable
private fun notificationAge(postTime: Long): String {
    val time by rememberCurrentTime()
    val minutes = (time - postTime) / 60_000L
    return when {
        minutes < 1 -> stringResource(R.string.notification_now)
        minutes < 60 -> "${minutes}m"
        minutes < 24 * 60 -> "${minutes / 60}h"
        else -> "${minutes / (24 * 60)}d"
    }
}

@Composable
private fun NotificationLine(notification: AppNotification, large: Boolean, onClick: () -> Unit) {
    val text = listOf(notification.title, notification.text).filter { it.isNotEmpty() }.joinToString(" · ")
    Row(
        Modifier
            .padding(top = 3.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            modifier = Modifier.weight(1f, fill = false),
            fontSize = if (large) 14.sp else 13.sp,
            color = LocalContentColor.current.copy(alpha = 0.88f),
            maxLines = if (large) 2 else 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (notification.count > 1) {
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(R.string.more_notifications, notification.count - 1),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

fun LabelWeight.toFontWeight(): FontWeight = when (this) {
    LabelWeight.Light -> FontWeight.Light
    LabelWeight.Normal -> FontWeight.Normal
    LabelWeight.Medium -> FontWeight.Medium
    LabelWeight.Bold -> FontWeight.Bold
}
