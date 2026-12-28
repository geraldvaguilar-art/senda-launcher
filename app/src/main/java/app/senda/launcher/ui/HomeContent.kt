package app.senda.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.senda.launcher.R
import app.senda.launcher.data.AppInfo
import app.senda.launcher.data.CalendarEvent
import app.senda.launcher.notifications.AppNotification
import app.senda.launcher.notifications.MediaInfo
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

@Composable
fun HomeContent(
    favorites: List<AppInfo>,
    notifications: Map<String, AppNotification>,
    event: CalendarEvent?,
    media: MediaInfo?,
    viewModel: LauncherViewModel,
    showDefaultBanner: Boolean,
    showNotificationBanner: Boolean,
    showSimpleBanner: Boolean,
    customizing: Boolean,
    homePresses: Int,
    actions: SystemActions,
    onOpenAllApps: () -> Unit,
    onCustomize: () -> Unit,
    onSimpleMode: () -> Unit,
    onEditFavorites: () -> Unit,
) {
    val haptics = LocalHaptics.current
    val content = LocalContentColor.current
    val showAddApps by viewModel.showAddApps.collectAsStateWithLifecycle()
    val time by rememberCurrentTime()
    val now = LocalDateTime.ofInstant(Instant.ofEpochMilli(time), ZoneId.systemDefault())
    LaunchedEffect(time) { viewModel.refreshCalendar() }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .nestedScroll(rememberOverscrollSwipe(up = true, onSwipe = onOpenAllApps))
            // Long-press on any empty spot enters the customisation mode.
            .pointerInput(customizing) {
                detectTapGestures(onLongPress = {
                    if (!customizing) {
                        haptics?.click()
                        onCustomize()
                    }
                })
            }
    ) {
        val minHeight = maxHeight
        // Open space above the clock. A long list of favorites scrolls instead of taking it.
        // The "Add apps" row is there for a while only: it takes its place from this space.
        val topSpace = if (showAddApps) 24.dp else (maxHeight * 0.14f).coerceAtLeast(48.dp)
        val scroll = rememberScrollState()
        LaunchedEffect(homePresses) { scroll.animateScrollTo(0) }
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = minHeight)
                    .padding(start = 40.dp, end = 4.dp, top = topSpace),
                // Clock and favorites sit together in the lower part of the screen.
                verticalArrangement = Arrangement.Bottom,
            ) {
                HomeHeader(
                    now = now,
                    event = event,
                    media = media,
                    viewModel = viewModel,
                    actions = actions,
                    onLongPress = onCustomize,
                )

                HomeWidgets(viewModel.widgets, Modifier.padding(top = 16.dp, end = 8.dp))

                // Bottom, within reach of the thumb: banners, favorites and the way to all apps.
                Column(Modifier.padding(top = 20.dp, bottom = 12.dp).navigationBarsPadding()) {
                    if (showSimpleBanner && !customizing) {
                        Banner(
                            title = stringResource(R.string.banner_simple_title),
                            action = stringResource(R.string.banner_simple_action),
                            onAction = onSimpleMode,
                            onLater = viewModel::hideSimpleOffer,
                        )
                    }
                    if (showDefaultBanner && !customizing) {
                        Banner(
                            title = stringResource(R.string.banner_default_title),
                            action = stringResource(R.string.banner_default_action),
                            onAction = actions.requestDefaultLauncher,
                            onLater = viewModel::hideDefaultBanner,
                        )
                    }
                    if (showNotificationBanner && !customizing) {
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
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onEditFavorites)
                                .padding(horizontal = 8.dp, vertical = 16.dp),
                            fontSize = 16.sp,
                            color = content.copy(alpha = 0.8f),
                        )
                    }
                    favorites.forEachIndexed { index, app ->
                        AppRow(
                            app = app,
                            notification = notifications[app.notificationKey],
                            place = RowPlace.Favorite(index, favorites.size),
                            viewModel = viewModel,
                            iconSize = 50.dp,
                            labelSize = 18.sp,
                        )
                    }
                    if (showAddApps && favorites.isNotEmpty() && !customizing) {
                        AddAppsRow(onAdd = { haptics?.tick(); onEditFavorites() }, onClose = viewModel::hideAddApps)
                    }

                    if (!customizing) {
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = onOpenAllApps, modifier = Modifier.weight(1f)) {
                                Column(Modifier.fillMaxWidth()) {
                                    Text(stringResource(R.string.all_apps), fontSize = 15.sp, color = content)
                                    Text(
                                        stringResource(R.string.swipe_hint),
                                        fontSize = 12.sp,
                                        color = content.copy(alpha = 0.6f),
                                    )
                                }
                            }
                            IconButton(onClick = { haptics?.tick(); onEditFavorites() }) {
                                Icon(Icons.Filled.Edit, stringResource(R.string.edit_favorites), tint = content.copy(alpha = 0.85f))
                            }
                            IconButton(onClick = { haptics?.tick(); onCustomize() }) {
                                Icon(Icons.Filled.Palette, stringResource(R.string.customize_hint), tint = content.copy(alpha = 0.85f))
                            }
                        }
                    } else {
                        // Leave room for the customisation bar.
                        Spacer(Modifier.height(110.dp))
                    }
                }
            }
        }
    }
}

/** Shows new users how to put more apps here. It goes away once they do, or with the cross. */
@Composable
private fun AddAppsRow(onAdd: () -> Unit, onClose: () -> Unit) {
    val content = LocalContentColor.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onAdd)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(50.dp * LocalSettings.current.iconScale).padding(3.dp)
                    .border(1.5.dp, content.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.Add, null, tint = content) }
            Text(stringResource(R.string.add_apps), Modifier.padding(start = 22.dp), fontSize = 18.sp, color = content.copy(alpha = 0.85f))
        }
        IconButton(onClick = onClose) {
            Icon(Icons.Filled.Close, stringResource(R.string.add_apps_close), tint = content.copy(alpha = 0.7f))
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
