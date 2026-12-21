package app.senda.launcher.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.senda.launcher.R
import app.senda.launcher.data.AppInfo

/** Picks the apps of the home screen and their order. */
@Composable
fun FavoritesEditor(
    apps: List<AppInfo>,
    favorites: List<AppInfo>,
    favoriteKeys: Set<String>,
    viewModel: LauncherViewModel,
    onClose: () -> Unit,
) {
    val haptics = LocalHaptics.current
    CompositionLocalProvider(LocalContentColor provides Color.White) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 40.dp),
    ) {
        item { PageHeader(stringResource(R.string.favorites_editor_title), onClose) }
        item {
            Text(
                stringResource(R.string.favorites_editor_hint),
                modifier = Modifier.padding(horizontal = 12.dp),
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.7f),
            )
        }

        if (favorites.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.on_home)) }
            itemsIndexed(favorites, key = { _, app -> "fav-" + app.key }) { index, app ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIcon(app, viewModel, 36.dp)
                    Spacer(Modifier.width(14.dp))
                    Text(
                        app.label,
                        modifier = Modifier.weight(1f),
                        fontSize = 18.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    IconButton(onClick = { haptics?.tick(); viewModel.moveFavorite(app, -1) }, enabled = index > 0) {
                        Icon(Icons.Filled.KeyboardArrowUp, stringResource(R.string.move_up), tint = Color.White.copy(alpha = if (index > 0) 1f else 0.25f))
                    }
                    IconButton(
                        onClick = { haptics?.tick(); viewModel.moveFavorite(app, 1) },
                        enabled = index < favorites.lastIndex,
                    ) {
                        Icon(
                            Icons.Filled.KeyboardArrowDown,
                            stringResource(R.string.move_down),
                            tint = Color.White.copy(alpha = if (index < favorites.lastIndex) 1f else 0.25f),
                        )
                    }
                    IconButton(onClick = { haptics?.click(); viewModel.removeFavorite(app) }) {
                        Icon(Icons.Filled.Close, stringResource(R.string.remove_favorite), tint = Color.White)
                    }
                }
            }
        }

        item { SectionTitle(stringResource(R.string.all_apps_section)) }
        items(apps, key = { "all-" + it.key }) { app ->
            val checked = app.key in favoriteKeys
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        haptics?.tick()
                        viewModel.toggleFavorite(app)
                    }
                    .padding(start = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIcon(app, viewModel, 36.dp)
                Spacer(Modifier.width(14.dp))
                Text(app.label, modifier = Modifier.weight(1f), fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Checkbox(
                    checked = checked,
                    onCheckedChange = {
                        haptics?.tick()
                        viewModel.toggleFavorite(app)
                    },
                    colors = CheckboxDefaults.colors(
                        checkedColor = MaterialTheme.colorScheme.primary,
                        uncheckedColor = Color.White.copy(alpha = 0.6f),
                    ),
                )
            }
        }
    }
}
}
