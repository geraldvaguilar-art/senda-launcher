package app.senda.launcher.ui

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.senda.launcher.R
import app.senda.launcher.data.CalendarReader
import app.senda.launcher.data.ClockColor
import app.senda.launcher.data.ClockStyle
import app.senda.launcher.data.ClockTone
import app.senda.launcher.data.FontChoice
import app.senda.launcher.data.IconColor
import app.senda.launcher.data.IconLook
import app.senda.launcher.data.IconShade
import app.senda.launcher.data.IconStyle
import app.senda.launcher.data.IconWeight
import app.senda.launcher.data.LabelWeight
import app.senda.launcher.data.SendaTint
import app.senda.launcher.data.Settings
import app.senda.launcher.data.StandardAccents
import app.senda.launcher.data.TextColorChoice
import kotlinx.coroutines.launch
import java.time.LocalDateTime

enum class CustomizeSheet { Themes, Widgets, Clock, Font, Colors, Icons }

/** The tool bar shown at the bottom of the screen while customising the home screen. */
@Composable
fun CustomizeBar(onOpen: (CustomizeSheet) -> Unit, onMore: () -> Unit, modifier: Modifier = Modifier) {
    val haptics = LocalHaptics.current
    val items = listOf<Triple<ImageVector, Int, () -> Unit>>(
        Triple(Icons.Filled.Style, R.string.sheet_themes) { onOpen(CustomizeSheet.Themes) },
        Triple(Icons.Filled.Widgets, R.string.sheet_widgets) { onOpen(CustomizeSheet.Widgets) },
        Triple(Icons.Filled.Schedule, R.string.sheet_clock) { onOpen(CustomizeSheet.Clock) },
        Triple(Icons.Filled.TextFields, R.string.sheet_font) { onOpen(CustomizeSheet.Font) },
        Triple(Icons.Filled.Palette, R.string.sheet_colors) { onOpen(CustomizeSheet.Colors) },
        Triple(Icons.Filled.Apps, R.string.sheet_icons) { onOpen(CustomizeSheet.Icons) },
        Triple(Icons.Filled.MoreHoriz, R.string.sheet_more, onMore),
    )
    Row(
        modifier
            .navigationBarsPadding()
            .padding(bottom = 16.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 4.dp, vertical = 6.dp),
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onPrimaryContainer) {
            items.forEach { (icon, label, action) ->
                Column(
                    Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .clickable {
                            haptics?.tick()
                            action()
                        }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(icon, contentDescription = null)
                    Text(
                        stringResource(label),
                        fontSize = 10.sp,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}

@Composable
fun CustomizeDoneButton(onDone: () -> Unit, modifier: Modifier = Modifier) {
    FilledIconButton(
        onClick = onDone,
        modifier = modifier.size(56.dp),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Icon(Icons.Filled.Check, contentDescription = stringResource(R.string.done))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizeSheetHost(
    sheet: CustomizeSheet,
    settings: Settings,
    viewModel: LauncherViewModel,
    hasNotificationAccess: Boolean,
    actions: SystemActions,
    onEditFavorites: () -> Unit,
    onAddWidget: () -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    fun close(then: () -> Unit = {}) {
        scope.launch { state.hide() }.invokeOnCompletion { onDismiss(); then() }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        // Drop the wallpaper text shadow inside the sheet.
        ProvideTextStyle(MaterialTheme.typography.bodyLarge) {
            Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 24.dp)) {
                when (sheet) {
                    CustomizeSheet.Themes -> OnDarkPanel { Column { ThemesSheet(settings, viewModel, actions) } }
                    CustomizeSheet.Widgets -> WidgetsSheet(
                        settings, viewModel, hasNotificationAccess, actions,
                        onEditFavorites = { close(onEditFavorites) },
                        onAddWidget = { close(onAddWidget) },
                    )
                    CustomizeSheet.Clock -> ClockSheet(settings, viewModel)
                    CustomizeSheet.Font -> OnDarkPanel { Column { FontSheet(settings, viewModel) } }
                    CustomizeSheet.Colors -> OnDarkPanel { Column { ColorSheet(settings, viewModel) } }
                    CustomizeSheet.Icons -> IconSheet(settings, viewModel)
                }
            }
        }
    }
}

@Composable
private fun SheetTitle(text: String) {
    Text(text, fontSize = 26.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 12.dp))
}

@Composable
private fun SheetSection(text: String) {
    Text(
        text,
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
    )
}

@Composable
private fun ToggleRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    val haptics = LocalHaptics.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { haptics?.tick(); onChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 17.sp)
            if (subtitle != null) {
                Text(subtitle, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = { haptics?.tick(); onChange(it) })
    }
}

@Composable
private fun ChoiceRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    titleFont: androidx.compose.ui.text.font.FontFamily? = null,
    leading: @Composable () -> Unit,
) {
    val haptics = LocalHaptics.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { haptics?.tick(); onClick() }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Spacer(Modifier.width(16.dp))
        Text(title, fontSize = 17.sp, fontFamily = titleFont, modifier = Modifier.weight(1f))
        RadioButton(selected = selected, onClick = { haptics?.tick(); onClick() })
    }
}

@Composable
private fun WidgetsSheet(
    settings: Settings,
    viewModel: LauncherViewModel,
    hasNotificationAccess: Boolean,
    actions: SystemActions,
    onEditFavorites: () -> Unit,
    onAddWidget: () -> Unit,
) {
    val context = LocalContext.current
    val calendarPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.updateSettings { it.copy(showNextEvent = granted) }
        viewModel.refreshCalendar()
    }
    LazyColumn(Modifier.heightIn(max = 560.dp)) {
        item { SheetTitle(stringResource(R.string.sheet_widgets_title)) }
        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onAddWidget)
                    .padding(vertical = 10.dp)
            ) {
                Text(stringResource(R.string.widget_add), fontSize = 17.sp)
                Text(stringResource(R.string.widget_add_hint), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            ToggleRow(stringResource(R.string.widget_date), null, settings.showDate) { v ->
                viewModel.updateSettings { it.copy(showDate = v) }
            }
        }
        item {
            ToggleRow(stringResource(R.string.widget_battery), null, settings.showBattery) { v ->
                viewModel.updateSettings { it.copy(showBattery = v) }
            }
        }
        item {
            ToggleRow(
                stringResource(R.string.widget_event),
                stringResource(R.string.widget_event_hint),
                settings.showNextEvent,
            ) { v ->
                if (v && !CalendarReader.hasPermission(context)) {
                    calendarPermission.launch(Manifest.permission.READ_CALENDAR)
                } else {
                    viewModel.updateSettings { it.copy(showNextEvent = v) }
                    viewModel.refreshCalendar()
                }
            }
        }
        item {
            ToggleRow(
                stringResource(R.string.widget_music),
                stringResource(if (hasNotificationAccess) R.string.widget_music_hint else R.string.widget_needs_access),
                settings.showMusic,
            ) { v ->
                viewModel.updateSettings { it.copy(showMusic = v) }
                if (v && !hasNotificationAccess) actions.openNotificationAccess()
            }
        }
        item {
            ToggleRow(
                stringResource(R.string.show_notifications),
                stringResource(if (hasNotificationAccess) R.string.show_notifications_hint else R.string.widget_needs_access),
                settings.showNotifications,
            ) { v ->
                viewModel.updateSettings { it.copy(showNotifications = v) }
                if (v && !hasNotificationAccess) actions.openNotificationAccess()
            }
        }
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onEditFavorites)
                    .padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(16.dp))
                Text(stringResource(R.string.edit_favorites), fontSize = 17.sp)
            }
        }
    }
}

@Composable
private fun <T> ClockChips(title: String, options: List<Pair<T, Int>>, selected: T, onSelect: (T) -> Unit) {
    val haptics = LocalHaptics.current
    // Wraps to more lines when needed, so no option stays hidden.
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, fontSize = 15.sp, modifier = Modifier.padding(end = 4.dp))
        options.forEach { (value, label) ->
            FilterChip(
                selected = value == selected,
                onClick = {
                    haptics?.tick()
                    onSelect(value)
                },
                label = { Text(stringResource(label)) },
            )
        }
    }
}

@Composable
private fun ClockSheet(settings: Settings, viewModel: LauncherViewModel) {
    val now = remember { LocalDateTime.now() }
    val haptics = LocalHaptics.current
    SheetTitle(stringResource(R.string.sheet_clock_title))
    ClockChips(
        stringResource(R.string.clock_color),
        listOf(ClockColor.Text to R.string.clock_color_text, ClockColor.Theme to R.string.clock_color_theme),
        settings.clockColor,
    ) { value -> viewModel.updateSettings { it.copy(clockColor = value) } }
    ClockChips(
        stringResource(R.string.clock_tone),
        listOf(
            ClockTone.Solid to R.string.clock_tone_solid,
            ClockTone.Alternate to R.string.clock_tone_alternate,
            ClockTone.Hours to R.string.clock_tone_hours,
        ),
        settings.clockTone,
    ) { value -> viewModel.updateSettings { it.copy(clockTone = value) } }
    Spacer(Modifier.height(12.dp))
    // Samples in the clock's real colours, on a background where they can always be read.
    val accent = MaterialTheme.colorScheme.primary
    val textColor = settings.textColor.color(accent)
    val themed = settings.clockColor == ClockColor.Theme
    val lightCard = (if (themed) accent else textColor).luminance() < 0.12f
    val ink = if (!themed) textColor else if (lightCard) Color(0xFF151515) else Color.White
    val card = if (lightCard) listOf(Color(0xFFF1ECE4), Color(0xFFD9D0C3))
        else listOf(lerp(accent, Color.Black, 0.72f), lerp(accent, Color.Black, 0.88f))
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.heightIn(max = 600.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(ClockStyle.entries) { style ->
            val selected = style == settings.clockStyle
            Box(
                Modifier
                    .height(120.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(card))
                    .border(
                        BorderStroke(3.dp, if (selected) MaterialTheme.colorScheme.primary else Color.Transparent),
                        RoundedCornerShape(22.dp),
                    )
                    .clickable {
                        haptics?.tick()
                        viewModel.updateSettings { it.copy(clockStyle = style) }
                    }
                    .padding(14.dp),
                contentAlignment = Alignment.BottomStart,
            ) {
                CompositionLocalProvider(LocalContentColor provides ink, LocalTextStyle provides LocalTextStyle.current.copy(color = ink)) {
                    if (style == ClockStyle.Hidden) {
                        Text(stringResource(R.string.clock_hidden), fontSize = 18.sp)
                    } else {
                        ClockText(style, now, scale = 0.5f)
                    }
                }
            }
        }
    }
}

@Composable
private fun FontSheet(settings: Settings, viewModel: LauncherViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            if (!viewModel.importFont(uri)) {
                Toast.makeText(context, R.string.font_invalid, Toast.LENGTH_LONG).show()
            }
        }
    }
    LazyColumn(Modifier.heightIn(max = 620.dp)) {
        item { SheetTitle(stringResource(R.string.sheet_font_title)) }
        item { SheetSection(stringResource(R.string.font_builtin)) }
        val fonts = FontChoice.entries.filter { it != FontChoice.Custom || settings.customFontPath != null }
        items(fonts) { font ->
            val family = remember(font, settings.customFontPath) { fontFamilyFor(font, settings.customFontPath) }
            ChoiceRow(
                titleFont = family,
                title = when (font) {
                    FontChoice.System -> stringResource(R.string.font_system)
                    FontChoice.Custom -> stringResource(R.string.font_custom)
                    else -> font.title
                },
                selected = font == settings.font,
                onClick = { viewModel.updateSettings { it.copy(font = font) } },
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Aa", fontFamily = family, fontSize = 18.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { picker.launch(arrayOf("font/*", "application/x-font-ttf", "application/x-font-otf", "application/octet-stream")) }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Add, null, tint = MaterialTheme.colorScheme.onPrimary)
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(stringResource(R.string.font_add), fontSize = 17.sp)
                    Text(stringResource(R.string.font_add_hint), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item { SheetSection(stringResource(R.string.text_size) + " · " + (settings.textScale * 100).toInt() + "%") }
        item {
            Slider(
                value = settings.textScale,
                onValueChange = { v -> viewModel.updateSettings { it.copy(textScale = Math.round(v * 20) / 20f) } },
                valueRange = 0.7f..1.4f,
                steps = 13,
            )
        }
        item { SheetSection(stringResource(R.string.label_weight)) }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LabelWeight.entries) { weight ->
                    FilterChip(
                        selected = weight == settings.labelWeight,
                        onClick = { viewModel.updateSettings { it.copy(labelWeight = weight) } },
                        label = {
                            Text(
                                stringResource(
                                    when (weight) {
                                        LabelWeight.Light -> R.string.weight_light
                                        LabelWeight.Normal -> R.string.weight_normal
                                        LabelWeight.Medium -> R.string.weight_medium
                                        LabelWeight.Bold -> R.string.weight_bold
                                    }
                                ),
                                fontWeight = weight.toFontWeight(),
                            )
                        },
                    )
                }
            }
        }
        item { SheetSection(stringResource(R.string.text_color)) }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TextColorChoice.entries) { choice ->
                    FilterChip(
                        selected = choice == settings.textColor,
                        onClick = { viewModel.updateSettings { it.copy(textColor = choice) } },
                        label = {
                            Text(
                                stringResource(
                                    when (choice) {
                                        TextColorChoice.White -> R.string.text_color_white
                                        TextColorChoice.Cream -> R.string.text_color_cream
                                        TextColorChoice.Accent -> R.string.text_color_accent
                                        TextColorChoice.Dark -> R.string.text_color_dark
                                        TextColorChoice.Green -> R.string.text_color_green
                                    }
                                )
                            )
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorSheet(settings: Settings, viewModel: LauncherViewModel) {
    val wallpaperColors = remember { viewModel.wallpaperColors() }
    SheetTitle(stringResource(R.string.sheet_colors_title))
    SheetSection(stringResource(R.string.colors_wallpaper))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ColorDot(null, settings.accentArgb == null) { viewModel.updateSettings { it.copy(accentArgb = null) } }
        wallpaperColors.forEach { argb ->
            ColorDot(argb, settings.accentArgb == argb) { viewModel.updateSettings { it.copy(accentArgb = argb) } }
        }
    }
    SheetSection(stringResource(R.string.colors_standard))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        StandardAccents.forEach { argb ->
            ColorDot(argb, settings.accentArgb == argb) { viewModel.updateSettings { it.copy(accentArgb = argb) } }
        }
    }
    SheetSection(stringResource(R.string.dimming))
    Slider(
        value = settings.dimming,
        onValueChange = { v -> viewModel.updateSettings { it.copy(dimming = v) } },
        valueRange = 0f..0.8f,
    )
}

@Composable
private fun ColorDot(argb: Long?, selected: Boolean, onClick: () -> Unit) {
    val haptics = LocalHaptics.current
    val fill = argb?.let { Brush.linearGradient(listOf(Color(it), Color(it))) }
        ?: Brush.sweepGradient(
            listOf(Color(0xFFFF8A7A), Color(0xFFF5E07A), Color(0xFF7FE0B5), Color(0xFF8EC9FF), Color(0xFFC5A3FF), Color(0xFFFF8A7A))
        )
    Box(
        Modifier
            .size(52.dp)
            .clip(CircleShape)
            .border(BorderStroke(3.dp, if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent), CircleShape)
            .padding(5.dp)
            .clip(CircleShape)
            .background(fill)
            .clickable { haptics?.tick(); onClick() },
        contentAlignment = Alignment.Center,
    ) {
        if (argb == null) Icon(Icons.Filled.AutoAwesome, null, tint = Color(0xFF161616), modifier = Modifier.size(20.dp))
        else if (selected) Icon(Icons.Filled.Check, null, tint = Color(0xFF161616))
    }
}

@Composable
private fun IconSheet(settings: Settings, viewModel: LauncherViewModel) {
    val packs = remember { viewModel.iconPacks() }
    val styles = listOf(
        IconStyle.Default to R.string.icons_default,
        IconStyle.Senda to R.string.icons_senda,
        IconStyle.Line to R.string.icons_line,
        IconStyle.Outline to R.string.icons_outline,
        IconStyle.Themed to R.string.icons_themed,
        IconStyle.Inverted to R.string.icons_inverted,
        IconStyle.Squircle to R.string.icons_squircle,
        IconStyle.Glyph to R.string.icons_glyph,
        IconStyle.Grayscale to R.string.icons_grayscale,
        IconStyle.Dot to R.string.icons_dot,
        IconStyle.None to R.string.icons_none,
    )
    val sample = viewModel.sampleApp()
    SheetTitle(stringResource(R.string.sheet_icons_title))
    IconStrip(settings, viewModel)
    LazyColumn(Modifier.heightIn(max = 560.dp)) {
        item {
            Text(
                stringResource(R.string.icons_adapt_hint),
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
            )
        }
        items(styles) { (style, label) ->
            Column {
                ChoiceRow(stringResource(label), settings.iconStyle == style, {
                    viewModel.updateSettings { it.copy(iconStyle = style) }
                }) {
                    IconPreview(sample, style, null, viewModel)
                }
                if (settings.iconStyle == style && (style == IconStyle.Line || style == IconStyle.Outline || style == IconStyle.Senda)) {
                    IconLookOptions(style, settings.iconLook) { look -> viewModel.updateSettings { it.copy(iconLook = look) } }
                }
            }
        }
        item { SheetSection(stringResource(R.string.icon_size) + " · " + (settings.iconScale * 100).toInt() + "%") }
        item {
            Slider(
                value = settings.iconScale,
                onValueChange = { v -> viewModel.updateSettings { it.copy(iconScale = Math.round(v * 20) / 20f) } },
                valueRange = 0.7f..1.3f,
                steps = 11,
            )
        }
        item { SheetSection(stringResource(R.string.icons_packs)) }
        if (packs.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.icons_packs_empty),
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(packs) { pack ->
            ChoiceRow(
                pack.label,
                settings.iconStyle == IconStyle.Pack && settings.iconPack == pack.packageName,
                { viewModel.updateSettings { it.copy(iconStyle = IconStyle.Pack, iconPack = pack.packageName) } },
            ) { IconPreview(sample, IconStyle.Pack, pack.packageName, viewModel) }
        }
    }
}

/** Some of the user's apps with the current icons, always in view while choosing. */
@Composable
private fun IconStrip(settings: Settings, viewModel: LauncherViewModel) {
    val apps = remember { viewModel.sampleApps(6) }
    if (!settings.showIcons || apps.isEmpty()) return
    val dark = settings.textColor.isDark
    CompositionLocalProvider(
        LocalSettings provides settings.copy(iconScale = 1f),
        LocalContentColor provides if (dark) Color(0xFF151515) else Color.White,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(if (dark) Color(0xFFE6E0D6) else Color(0xFF3A4046))
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            apps.forEach { AppIcon(it, viewModel, 40.dp) }
        }
    }
}

/** What can be changed in the drawn styles. */
@Composable
private fun IconLookOptions(style: IconStyle, look: IconLook, onChange: (IconLook) -> Unit) {
    Column(Modifier.padding(start = 12.dp, bottom = 8.dp)) {
        if (style == IconStyle.Senda) {
            ClockChips(
                stringResource(R.string.icon_color),
                listOf(
                    SendaTint.Forest to R.string.icon_tint_forest,
                    SendaTint.Night to R.string.icon_tint_night,
                    SendaTint.Coast to R.string.icon_tint_coast,
                    SendaTint.Sunset to R.string.icon_tint_sunset,
                ),
                look.tint,
            ) { onChange(look.copy(tint = it)) }
            return@Column
        }
        if (style == IconStyle.Line) {
            ClockChips(
                stringResource(R.string.icon_color),
                listOf(IconColor.App to R.string.icon_color_app, IconColor.Theme to R.string.icon_color_theme),
                look.color,
            ) { onChange(look.copy(color = it)) }
            ClockChips(
                stringResource(R.string.icon_shade),
                listOf(
                    IconShade.Light to R.string.icon_shade_light,
                    IconShade.Vivid to R.string.icon_shade_vivid,
                    IconShade.Dark to R.string.icon_shade_dark,
                ),
                look.shade,
            ) { onChange(look.copy(shade = it)) }
        } else {
            ClockChips(
                stringResource(R.string.icon_fill),
                listOf(false to R.string.icon_fill_no, true to R.string.icon_fill_yes),
                look.filled,
            ) { onChange(look.copy(filled = it)) }
        }
        ClockChips(
            stringResource(R.string.icon_weight),
            listOf(
                IconWeight.Thin to R.string.icon_weight_thin,
                IconWeight.Normal to R.string.icon_weight_normal,
                IconWeight.Bold to R.string.icon_weight_bold,
            ),
            look.weight,
        ) { onChange(look.copy(weight = it)) }
    }
}

/** Shows how one app looks in a given icon style. */
@Composable
private fun IconPreview(app: app.senda.launcher.data.AppInfo?, style: IconStyle, pack: String?, viewModel: LauncherViewModel) {
    if (app == null || style == IconStyle.None) {
        IconBadge(Color.Transparent)
        return
    }
    val base = LocalSettings.current
    CompositionLocalProvider(
        LocalSettings provides base.copy(iconStyle = style, iconPack = pack ?: base.iconPack, iconScale = 1f),
        LocalContentColor provides Color.White,
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color(0xFF2A2A2A)),
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(app, viewModel, 36.dp)
        }
    }
}

@Composable
private fun IconBadge(color: Color) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(color)
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), CircleShape)
    )
}

