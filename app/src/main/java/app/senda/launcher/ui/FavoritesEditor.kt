package app.senda.launcher.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex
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
    val listState = rememberLazyListState()
    val byKey = remember(apps) { apps.associateBy { it.key } }

    // Local copy of the order while dragging; saved when the finger is lifted.
    val order = remember { mutableStateListOf<String>() }
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(favorites) {
        if (draggingKey == null) {
            order.clear()
            order.addAll(favorites.map { it.key })
        }
    }

    fun startDrag(key: String) {
        draggingKey = key
        dragOffset = 0f
        haptics?.click()
    }

    fun dragBy(dy: Float) {
        val key = draggingKey ?: return
        dragOffset += dy
        val items = listState.layoutInfo.visibleItemsInfo
        val current = items.firstOrNull { it.key == "fav-$key" } ?: return
        val center = current.offset + dragOffset + current.size / 2f
        val target = items.firstOrNull {
            it.key != current.key && (it.key as? String)?.startsWith("fav-") == true &&
                center > it.offset && center < it.offset + it.size
        } ?: return
        val from = order.indexOf(key)
        val to = order.indexOf((target.key as String).removePrefix("fav-"))
        if (from < 0 || to < 0) return
        order.add(to, order.removeAt(from))
        dragOffset -= (target.offset - current.offset)
        haptics?.tick()
    }

    fun endDrag() {
        if (draggingKey != null) viewModel.setFavoriteOrder(order.toList())
        draggingKey = null
        dragOffset = 0f
    }

    CompositionLocalProvider(LocalContentColor provides Color.White) {
    LazyColumn(
        Modifier.fillMaxSize(),
        state = listState,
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

        if (order.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.on_home)) }
            items(order, key = { "fav-$it" }) { key ->
                val app = byKey[key] ?: return@items
                val dragging = key == draggingKey
                val dragModifier = Modifier.pointerInput(key) {
                    detectDragGestures(
                        onDragStart = { startDrag(key) },
                        onDrag = { change, amount ->
                            change.consume()
                            dragBy(amount.y)
                        },
                        onDragEnd = { endDrag() },
                        onDragCancel = { endDrag() },
                    )
                }
                Row(
                    Modifier
                        .then(if (dragging) Modifier.zIndex(1f) else Modifier.animateItem())
                        .graphicsLayer {
                            translationY = if (dragging) dragOffset else 0f
                            val lift = if (dragging) 1.03f else 1f
                            scaleX = lift
                            scaleY = lift
                        }
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (dragging) Color.White.copy(alpha = 0.14f) else Color.Transparent)
                        .pointerInput(key) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { startDrag(key) },
                                onDrag = { change, amount ->
                                    change.consume()
                                    dragBy(amount.y)
                                },
                                onDragEnd = { endDrag() },
                                onDragCancel = { endDrag() },
                            )
                        }
                        .padding(start = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Filled.DragHandle,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = dragModifier
                            .padding(end = 10.dp)
                            .size(28.dp),
                    )
                    AppIcon(app, viewModel, 36.dp)
                    Spacer(Modifier.width(14.dp))
                    Text(
                        app.label,
                        modifier = Modifier.weight(1f).padding(vertical = 14.dp),
                        fontSize = 18.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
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
