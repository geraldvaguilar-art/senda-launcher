package app.senda.launcher.ui

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.senda.launcher.R
import app.senda.launcher.data.AppInfo
import app.senda.launcher.data.SimpleBackground
import app.senda.launcher.data.SimpleIcons
import app.senda.launcher.data.SimpleMode
import app.senda.launcher.data.SimpleTextSize

/** Settings of the simple mode, for whoever sets up the phone. Turning it on or off changes the screen right away. */
@Composable
fun SimpleModeScreen(viewModel: LauncherViewModel, onClose: () -> Unit) {
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val mode by viewModel.simple.collectAsStateWithLifecycle()
    val chosen by viewModel.simpleApps.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val isDefaultLauncher by viewModel.isDefaultLauncher.collectAsStateWithLifecycle()
    val actions = rememberSystemActions(viewModel)

    fun toggle(app: AppInfo) {
        haptics?.tick()
        if (app !in chosen && chosen.size >= SimpleMode.MAX_APPS) {
            Toast.makeText(context, context.getString(R.string.simple_apps_full, SimpleMode.MAX_APPS), Toast.LENGTH_SHORT).show()
        } else {
            viewModel.setSimpleApps(if (app in chosen) chosen - app else chosen + app)
        }
    }

    CompositionLocalProvider(LocalContentColor provides Color.White) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 40.dp),
        ) {
            item { PageHeader(stringResource(R.string.simple_mode), onClose) }
            item {
                SwitchRow(stringResource(R.string.simple_enabled), stringResource(R.string.simple_enabled_hint), mode.enabled) {
                    haptics?.click()
                    viewModel.setSimpleEnabled(it)
                }
            }
            if (!isDefaultLauncher) item {
                ClickRow(
                    stringResource(R.string.banner_default_title),
                    stringResource(R.string.simple_default_hint),
                    actions.requestDefaultLauncher,
                )
            }
            item {
                SwitchRow(stringResource(R.string.simple_locked), stringResource(R.string.simple_locked_hint), mode.locked) { v ->
                    haptics?.tick()
                    viewModel.updateSimple { it.copy(locked = v) }
                }
            }
            item {
                SwitchRow(stringResource(R.string.simple_all_apps), stringResource(R.string.simple_all_apps_hint), mode.showAllApps) { v ->
                    haptics?.tick()
                    viewModel.updateSimple { it.copy(showAllApps = v) }
                }
            }
            item { Label(stringResource(R.string.simple_text_size)) }
            item {
                ChipRow(
                    listOf(
                        SimpleTextSize.Big to R.string.simple_text_big,
                        SimpleTextSize.Bigger to R.string.simple_text_bigger,
                        SimpleTextSize.Huge to R.string.simple_text_huge,
                    ),
                    mode.textSize,
                ) { v ->
                    haptics?.tick()
                    viewModel.updateSimple { it.copy(textSize = v) }
                }
            }
            item { Label(stringResource(R.string.sheet_icons)) }
            item {
                ChipRow(
                    listOf(
                        SimpleIcons.Drawings to R.string.icons_line,
                        SimpleIcons.Original to R.string.icons_default,
                        SimpleIcons.Home to R.string.simple_icons_home,
                    ),
                    mode.icons,
                ) { v ->
                    haptics?.tick()
                    viewModel.updateSimple { it.copy(icons = v) }
                }
            }
            item { Label(stringResource(R.string.simple_background)) }
            item {
                ChipRow(
                    listOf(
                        SimpleBackground.Dark to R.string.simple_background_dark,
                        SimpleBackground.Light to R.string.simple_background_light,
                        SimpleBackground.Wallpaper to R.string.simple_background_wallpaper,
                        SimpleBackground.Contrast to R.string.simple_background_contrast,
                    ),
                    mode.background,
                ) { v ->
                    haptics?.tick()
                    viewModel.updateSimple { it.copy(background = v) }
                }
            }
            if (mode.background == SimpleBackground.Wallpaper) {
                item { Label(stringResource(R.string.dimming)) }
                item {
                    val label = stringResource(R.string.dimming)
                    Slider(
                        value = mode.dimming,
                        onValueChange = { v -> viewModel.updateSimple { it.copy(dimming = v) } },
                        valueRange = SimpleMode.MIN_DIMMING..SimpleMode.MAX_DIMMING,
                        modifier = Modifier.padding(horizontal = 12.dp).semantics { contentDescription = label },
                    )
                }
                item { ClickRow(stringResource(R.string.settings_wallpaper), null, actions.pickWallpaper) }
            }
            if (mode.background == SimpleBackground.Contrast) {
                item { Label(stringResource(R.string.simple_text_color)) }
                item {
                    ChipRow(listOf(false to R.string.simple_text_white, true to R.string.simple_text_yellow), mode.yellow) { v ->
                        haptics?.tick()
                        viewModel.updateSimple { it.copy(yellow = v) }
                    }
                }
            }

            item { SectionTitle(stringResource(R.string.simple_apps, chosen.size, SimpleMode.MAX_APPS)) }
            itemsIndexed(chosen, key = { _, app -> "on-" + app.key }) { index, app ->
                AppLine(app, viewModel, Modifier.animateItem()) {
                    if (index > 0) IconButton(onClick = {
                        haptics?.tick()
                        viewModel.setSimpleApps(chosen.toMutableList().apply { add(index - 1, removeAt(index)) })
                    }) {
                        Icon(Icons.Filled.ArrowUpward, stringResource(R.string.simple_move_up, app.label), tint = Color.White)
                    }
                    IconButton(onClick = { toggle(app) }) {
                        Icon(Icons.Filled.Close, stringResource(R.string.simple_remove, app.label), tint = Color.White)
                    }
                }
            }

            item { SectionTitle(stringResource(R.string.all_apps_section)) }
            items(apps, key = { "all-" + it.key }) { app ->
                AppLine(app, viewModel, Modifier.clip(RoundedCornerShape(14.dp)).clickable { toggle(app) }) {
                    Checkbox(
                        checked = app in chosen,
                        onCheckedChange = { toggle(app) },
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

@Composable
private fun AppLine(app: AppInfo, viewModel: LauncherViewModel, modifier: Modifier, end: @Composable () -> Unit) {
    Row(
        modifier.fillMaxWidth().padding(start = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(app, viewModel, 36.dp)
        Spacer(Modifier.width(14.dp))
        Text(app.label, modifier = Modifier.weight(1f), fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        end()
    }
}
