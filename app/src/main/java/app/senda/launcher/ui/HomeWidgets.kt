package app.senda.launcher.ui

import android.appwidget.AppWidgetHostView
import android.view.View
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.senda.launcher.R
import app.senda.launcher.widgets.HomeWidget
import app.senda.launcher.widgets.WidgetHost

/** The widgets of other apps, between the clock and the favorites. */
@Composable
fun HomeWidgets(host: WidgetHost, modifier: Modifier = Modifier) {
    val widgets by host.widgets.collectAsStateWithLifecycle()
    if (widgets.isEmpty()) return
    val haptics = LocalHaptics.current
    var editing by remember { mutableStateOf<Int?>(null) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        widgets.forEachIndexed { index, widget ->
            key(widget.id) {
                HomeWidgetItem(
                    widget = widget,
                    host = host,
                    editing = editing == widget.id,
                    canGoUp = index > 0,
                    canGoDown = index < widgets.lastIndex,
                    onEdit = {
                        haptics?.click()
                        editing = widget.id
                    },
                    onDone = { editing = null },
                )
            }
        }
    }
}

@Composable
private fun HomeWidgetItem(
    widget: HomeWidget,
    host: WidgetHost,
    editing: Boolean,
    canGoUp: Boolean,
    canGoDown: Boolean,
    onEdit: () -> Unit,
    onDone: () -> Unit,
) {
    var height by remember(widget.height) { mutableFloatStateOf(widget.height.toFloat()) }
    val shape = RoundedCornerShape(24.dp)
    Column {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(height.dp)
                .then(if (editing) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape) else Modifier)
                .onLongPress(onEdit)
        ) {
            val width = maxWidth.value
            AndroidView(
                factory = { context -> host.createView(context, widget.id) ?: View(context) },
                modifier = Modifier.fillMaxWidth().height(height.dp),
                update = { view ->
                    val size = width to widget.height
                    if (view is AppWidgetHostView && view.getTag(R.id.widget_size) != size) {
                        view.setTag(R.id.widget_size, size)
                        host.resize(view, width, widget.height.toFloat())
                    }
                },
            )
        }
        if (editing) {
            WidgetControls(widget, host, height, { height = it }, canGoUp, canGoDown, onDone)
        }
    }
}

@Composable
private fun WidgetControls(
    widget: HomeWidget,
    host: WidgetHost,
    height: Float,
    onHeight: (Float) -> Unit,
    canGoUp: Boolean,
    canGoDown: Boolean,
    onDone: () -> Unit,
) {
    val activity = LocalActivity.current
    val haptics = LocalHaptics.current
    val info = remember(widget.id) { host.info(widget.id) }

    @Composable
    fun action(icon: ImageVector, label: Int, enabled: Boolean = true, onClick: () -> Unit) {
        IconButton(enabled = enabled, onClick = { haptics?.tick(); onClick() }) { Icon(icon, stringResource(label)) }
    }

    Column(
        Modifier
            .padding(top = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.widget_height), fontSize = 14.sp, modifier = Modifier.padding(end = 12.dp))
            Slider(
                value = height,
                onValueChange = onHeight,
                onValueChangeFinished = { host.setHeight(widget.id, height.toInt()) },
                valueRange = WidgetHost.MIN_HEIGHT.toFloat()..WidgetHost.MAX_HEIGHT.toFloat(),
                modifier = Modifier.weight(1f),
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            action(Icons.Filled.KeyboardArrowUp, R.string.move_up, canGoUp) { host.move(widget.id, -1) }
            action(Icons.Filled.KeyboardArrowDown, R.string.move_down, canGoDown) { host.move(widget.id, 1) }
            if (info != null && host.canReconfigure(info) && activity != null) {
                action(Icons.Filled.Settings, R.string.widget_configure) { host.reconfigure(activity, widget.id) }
            }
            action(Icons.Filled.Delete, R.string.widget_remove) {
                onDone()
                host.remove(widget.id)
            }
            action(Icons.Filled.Check, R.string.done) { onDone() }
        }
    }
}

/**
 * Long press over a widget. The widget still gets every touch; when the press is long enough the
 * rest of the gesture is taken away from it, so that lifting the finger does not open anything.
 */
@Composable
private fun Modifier.onLongPress(action: () -> Unit): Modifier {
    val latest by rememberUpdatedState(action)
    return this
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val ended = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    while (true) {
                        val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed ||
                            (change.position - down.position).getDistance() > viewConfiguration.touchSlop
                        ) break
                    }
                }
                if (ended != null) return@awaitEachGesture
                latest()
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    event.changes.forEach { it.consume() }
                } while (event.changes.any { it.pressed })
            }
        }
        // The empty space behind also waits for a long press; it must not see this one.
        .pointerInput(Unit) {
            awaitEachGesture { awaitFirstDown(requireUnconsumed = false).consume() }
        }
}
