package app.senda.launcher.ui

import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.drawable.toBitmap
import app.senda.launcher.R
import app.senda.launcher.data.AppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.ceil

private class WidgetApp(val app: AppInfo, val widgets: List<AppWidgetProviderInfo>)

/** Every app that has widgets, from A to Z. Tapping one shows its widgets and tapping a widget adds it. */
@Composable
fun WidgetPicker(viewModel: LauncherViewModel, apps: List<AppInfo>, onClose: () -> Unit) {
    val haptics = LocalHaptics.current
    val settings = LocalSettings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var open by remember { mutableStateOf<String?>(null) }
    val groups by produceState<List<WidgetApp>?>(null, apps) {
        value = withContext(Dispatchers.IO) {
            val byApp = runCatching { viewModel.widgets.providers() }.getOrDefault(emptyList())
                .groupBy { AppInfo.notificationKey(it.provider.packageName, it.profile) }
            // Some apps have several icons; their widgets go under the one with the name of the app.
            val icons = apps.groupBy { it.notificationKey }
            apps.filter { app ->
                val same = icons.getValue(app.notificationKey)
                same.size == 1 || app == (same.firstOrNull { it.originalLabel == it.packageLabel(context) } ?: same.first())
            }.mapNotNull { app -> byApp[app.notificationKey]?.let { WidgetApp(app, it) } }
        }
    }
    val list = groups.orEmpty()
    val rows = remember(list) {
        buildList<Any> {
            list.forEachIndexed { i, group ->
                if (i == 0 || list[i - 1].app.letter != group.app.letter) add(group.app.letter)
                add(group)
            }
        }
    }

    CompositionLocalProvider(LocalContentColor provides Color.White) {
        val rail: @Composable () -> Unit = {
            AlphabetRail(
                letters = rows.filterIsInstance<Char>(),
                // One more for the header of the page.
                onScrub = { letter -> listState.requestScrollToItem(rows.indexOf(letter) + 1) },
                onScrubEnd = {},
                onLeftEdge = settings.leftHanded,
            )
        }
        Row(Modifier.fillMaxSize()) {
            if (settings.leftHanded) rail()
            LazyColumn(
                Modifier.weight(1f),
                state = listState,
                contentPadding = PaddingValues(start = 12.dp, top = 8.dp, bottom = 40.dp),
            ) {
                item {
                    Column {
                        PageHeader(stringResource(R.string.widget_pick), onClose)
                        if (groups != null && list.isEmpty()) {
                            Text(stringResource(R.string.widget_none), Modifier.padding(12.dp), fontSize = 16.sp)
                        }
                    }
                }
                items(rows, key = { if (it is WidgetApp) it.app.key else "letter-$it" }) { row ->
                    if (row !is WidgetApp) {
                        Text(row.toString(), Modifier.padding(start = 12.dp, top = 14.dp, bottom = 6.dp), fontSize = 20.sp)
                        return@items
                    }
                    val app = row.app
                    val widgets = row.widgets
                    Column {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    haptics?.tick()
                                    open = if (open == app.key) null else app.key
                                    // Its widgets open below, so bring it to the top.
                                    if (open != null) scope.launch { listState.animateScrollToItem(rows.indexOf(row) + 1) }
                                }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppIcon(app, viewModel, 46.dp)
                            Spacer(Modifier.width(18.dp))
                            Column {
                                Text(app.label, fontSize = 18.sp)
                                Text(
                                    pluralStringResource(R.plurals.widget_count, widgets.size, widgets.size),
                                    fontSize = 13.sp,
                                    color = Color.White.copy(alpha = 0.7f),
                                )
                            }
                        }
                        if (open == app.key) widgets.forEach { WidgetChoice(app, it, viewModel) }
                    }
                }
            }
            if (!settings.leftHanded) rail()
        }
    }
}

@Composable
private fun WidgetChoice(app: AppInfo, info: AppWidgetProviderInfo, viewModel: LauncherViewModel) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val haptics = LocalHaptics.current
    // The picture comes first; without one, a live preview. The first value stands for "still loading".
    val preview by produceState<Preview?>(null, info) {
        val image = withContext(Dispatchers.IO) { loadPicture(context, info) }
        value = Preview(image, if (image == null) viewModel.widgets.previewView(context, info) else null)
    }
    val name = remember(info) { info.loadLabel(context.packageManager).orEmpty() }
    val description = remember(info) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) info.loadDescription(context)?.toString() else null
    }
    val density = context.resources.displayMetrics.density
    Column(
        Modifier
            .padding(start = 8.dp, end = 8.dp, bottom = 10.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White.copy(alpha = 0.1f))
            .clickable {
                haptics?.click()
                activity?.let { viewModel.widgets.add(it, info) }
            }
            .padding(16.dp)
    ) {
        Box(Modifier.fillMaxWidth().padding(bottom = 12.dp), contentAlignment = Alignment.Center) {
            val image = preview?.image
            val view = preview?.view
            if (image != null) {
                Image(image, null, Modifier.heightIn(max = 150.dp))
            } else if (view != null) {
                AndroidView(
                    factory = { view },
                    modifier = Modifier
                        .width((info.minWidth / density).coerceIn(80f, 280f).dp)
                        .height((info.minHeight / density).coerceIn(60f, 200f).dp)
                        .clearAndSetSemantics {},
                )
                // Keeps the touches away from the live preview, so that they reach the card.
                Box(Modifier.matchParentSize().pointerInput(Unit) {})
            } else {
                AppIcon(app, viewModel, 46.dp)
            }
        }
        Text(name.ifBlank { app.label }, fontSize = 16.sp)
        if (!description.isNullOrBlank()) {
            Text(description, fontSize = 13.sp, color = Color.White.copy(alpha = 0.7f))
        }
        Text(cells(info, density), fontSize = 13.sp, color = Color.White.copy(alpha = 0.7f))
    }
}

private class Preview(val image: ImageBitmap?, val view: AppWidgetHostView?)

private fun loadPicture(context: Context, info: AppWidgetProviderInfo): ImageBitmap? = runCatching {
    val picture = info.loadPreviewImage(context, 0) ?: return null
    val width = picture.intrinsicWidth.coerceAtLeast(1)
    val height = picture.intrinsicHeight.coerceAtLeast(1)
    val scale = minOf(1f, MAX_PREVIEW / maxOf(width, height))
    picture.toBitmap((width * scale).toInt().coerceAtLeast(1), (height * scale).toInt().coerceAtLeast(1)).asImageBitmap()
}.getOrNull()

private fun AppInfo.packageLabel(context: Context): String =
    activityInfo.applicationInfo.loadLabel(context.packageManager).toString().trim()

private const val MAX_PREVIEW = 800f

/** The size of a widget as other launchers write it, "4 × 2". */
private fun cells(info: AppWidgetProviderInfo, density: Float): String {
    fun count(px: Int) = ceil((px / density + 30) / 70).toInt().coerceAtLeast(1)
    val new = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val width = if (new && info.targetCellWidth > 0) info.targetCellWidth else count(info.minWidth)
    val height = if (new && info.targetCellHeight > 0) info.targetCellHeight else count(info.minHeight)
    return "$width × $height"
}
