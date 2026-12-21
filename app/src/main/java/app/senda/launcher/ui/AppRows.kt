package app.senda.launcher.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import app.senda.launcher.data.LabelWeight
import app.senda.launcher.notifications.AppNotification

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
    var menuOpen by remember { mutableStateOf(false) }

    Box(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .combinedClickable(
                    onClick = { viewModel.launch(app) },
                    onLongClick = {
                        haptics?.click()
                        menuOpen = true
                    },
                )
                .padding(horizontal = 8.dp, vertical = if (place is RowPlace.Favorite) 10.dp else 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (settings.showIcons) {
                AppIcon(app, viewModel, iconSize)
                Spacer(Modifier.width(if (place is RowPlace.Favorite) 20.dp else 16.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    app.label,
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
        Box(
            Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text,
            modifier = Modifier.weight(1f, fill = false),
            fontSize = if (large) 14.sp else 13.sp,
            color = LocalContentColor.current.copy(alpha = 0.78f),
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
