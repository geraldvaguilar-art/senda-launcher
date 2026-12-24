package app.senda.launcher.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.senda.launcher.R
import app.senda.launcher.data.HapticLevel
import app.senda.launcher.data.Settings

private const val REPO_URL = "https://github.com/geraldvaguilar-art/senda-launcher"

@Composable
fun SettingsScreen(
    settings: Settings,
    viewModel: LauncherViewModel,
    actions: SystemActions,
    onEditFavorites: () -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val haptics = LocalHaptics.current
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: ""
    }
    fun update(transform: (Settings) -> Settings) = viewModel.updateSettings(transform)

    CompositionLocalProvider(LocalContentColor provides Color.White) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 40.dp),
    ) {
        item { PageHeader(stringResource(R.string.settings_title), onClose) }

        item { SectionTitle(stringResource(R.string.section_home)) }
        item {
            ClickRow(stringResource(R.string.edit_favorites), stringResource(R.string.edit_favorites_hint), onEditFavorites)
        }

        item { SectionTitle(stringResource(R.string.section_behaviour)) }
        item { Label(stringResource(R.string.dimming)) }
        item {
            Slider(
                value = settings.dimming,
                onValueChange = { v -> update { it.copy(dimming = v) } },
                valueRange = 0f..0.8f,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }
        item { Label(stringResource(R.string.haptics)) }
        item {
            ChipRow(
                options = listOf(
                    HapticLevel.Off to R.string.haptics_off,
                    HapticLevel.Soft to R.string.haptics_soft,
                    HapticLevel.Medium to R.string.haptics_medium,
                    HapticLevel.Strong to R.string.haptics_strong,
                ),
                selected = settings.haptics,
            ) { level ->
                update { it.copy(haptics = level) }
                // Let the user feel the new level right away.
                Haptics(context, level).click()
            }
        }
        item {
            SwitchRow(
                stringResource(R.string.show_notifications),
                stringResource(R.string.show_notifications_hint),
                settings.showNotifications,
            ) { v -> update { it.copy(showNotifications = v) } }
        }
        item {
            SwitchRow(stringResource(R.string.left_handed), stringResource(R.string.left_handed_hint), settings.leftHanded) { v ->
                haptics?.tick()
                update { it.copy(leftHanded = v) }
            }
        }

        item {
            SwitchRow(stringResource(R.string.sort_by_use), stringResource(R.string.sort_by_use_hint), settings.sortByUse) { v ->
                haptics?.tick()
                update { it.copy(sortByUse = v) }
            }
        }
        item {
            SwitchRow(stringResource(R.string.rotate), stringResource(R.string.rotate_hint), settings.rotate) { v ->
                haptics?.tick()
                update { it.copy(rotate = v) }
            }
        }

        item { SectionTitle(stringResource(R.string.section_system)) }
        item { ClickRow(stringResource(R.string.settings_default_launcher), null, actions.openHomeSettings) }
        item { ClickRow(stringResource(R.string.settings_notifications), null, actions.openNotificationAccess) }
        item { ClickRow(stringResource(R.string.settings_wallpaper), null, actions.pickWallpaper) }
        item { ClickRow(stringResource(R.string.settings_system), null, actions.openSystemSettings) }
        item {
            ClickRow(stringResource(R.string.about, version), stringResource(R.string.about_hint)) {
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(REPO_URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
        }
    }
    }
}

@Composable
fun PageHeader(title: String, onBack: () -> Unit) {
    Row(Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back), tint = Color.White)
        }
        Spacer(Modifier.width(4.dp))
        Text(title, fontSize = 30.sp, fontWeight = FontWeight.Light)
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text.uppercase(),
        modifier = Modifier.padding(start = 12.dp, top = 28.dp, bottom = 6.dp),
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.5.sp,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun Label(text: String) {
    Text(
        text,
        modifier = Modifier.padding(start = 12.dp, top = 14.dp, bottom = 8.dp),
        fontSize = 15.sp,
        color = Color.White.copy(alpha = 0.75f),
    )
}

@Composable
private fun ClickRow(title: String, subtitle: String?, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Text(title, fontSize = 18.sp)
        if (subtitle != null) Text(subtitle, fontSize = 13.sp, color = Color.White.copy(alpha = 0.6f))
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 18.sp)
            Text(subtitle, fontSize = 13.sp, color = Color.White.copy(alpha = 0.6f))
        }
        Switch(checked = checked, onCheckedChange = onChange, colors = SwitchDefaults.colors())
    }
}

@Composable
private fun <T> ChipRow(options: List<Pair<T, Int>>, selected: T, onSelect: (T) -> Unit) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
        items(options) { (value, label) ->
            FilterChip(
                selected = value == selected,
                onClick = { onSelect(value) },
                label = { Text(stringResource(label)) },
                colors = FilterChipDefaults.filterChipColors(
                    labelColor = Color.White,
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
}

