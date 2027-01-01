package app.senda.launcher.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.senda.launcher.R
import app.senda.launcher.data.AutoBy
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
import app.senda.launcher.data.TextColorChoice
import java.time.LocalDateTime

/** A ready-made look: font, clock, colours and icons in one tap. Behaviour settings are kept. */
data class ThemePreset(
    @StringRes val name: Int,
    val font: FontChoice,
    val clock: ClockStyle,
    val accent: Long?,
    val icons: IconStyle,
    val textColor: TextColorChoice,
    val weight: LabelWeight,
    val dimming: Float,
    val previewTop: Long,
    val previewBottom: Long,
    val tone: ClockTone = ClockTone.Solid,
    val look: IconLook = IconLook(),
    /** null leaves the clock colour as it is. */
    val clockColor: ClockColor? = null,
    /** The picture that goes with the theme. It is only set when the person asks for it. */
    @DrawableRes val wallpaper: Int? = null,
) {
    fun applyTo(s: Settings) = s.copy(
        font = font, clockStyle = clock, clockTone = tone, accentArgb = accent, iconStyle = icons, iconLook = look,
        textColor = textColor, labelWeight = weight, dimming = dimming, clockColor = clockColor ?: s.clockColor,
    )
}

/** The look of a new install. */
val SendaPreset = ThemePreset(
    R.string.theme_senda, FontChoice.Manrope, ClockStyle.Senda, 0xFFF59C62, IconStyle.Senda, TextColorChoice.Cream,
    LabelWeight.Normal, 0.12f, 0xFF17514A, 0xFF071F1B, clockColor = ClockColor.Text, wallpaper = R.drawable.wallpaper_senda_dark,
)

/** The two that alternate with the automatic theme. */
private val SendaLight = ThemePreset(
    R.string.theme_senda_light, FontChoice.Manrope, ClockStyle.Senda, 0xFFB4541A, IconStyle.Senda, TextColorChoice.Green,
    LabelWeight.Medium, 0f, 0xFFF1E5CF, 0xFF7FA391, clockColor = ClockColor.Text, wallpaper = R.drawable.wallpaper_senda_light,
)
private val SendaNight = ThemePreset(
    R.string.theme_senda_night, FontChoice.Manrope, ClockStyle.Senda, 0xFFA9BBF5, IconStyle.Senda, TextColorChoice.White,
    LabelWeight.Normal, 0f, 0xFF141D38, 0xFF03050A, look = IconLook(tint = SendaTint.Night), clockColor = ClockColor.Text,
    wallpaper = R.drawable.wallpaper_senda_night,
)

fun autoPreset(dark: Boolean) = if (dark) SendaNight else SendaLight

/** Only the colours: the font, the clock and the icons stay as the person left them. */
fun ThemePreset.applyColors(s: Settings) =
    s.copy(accentArgb = accent, textColor = textColor, dimming = dimming, iconLook = s.iconLook.copy(tint = look.tint))

val ThemePresets = listOf(
    SendaPreset,
    SendaLight,
    SendaNight,
    ThemePreset(
        R.string.theme_senda_coast, FontChoice.Manrope, ClockStyle.Senda, 0xFFFFD27A, IconStyle.Senda, TextColorChoice.White,
        LabelWeight.Normal, 0.08f, 0xFF4E9DB5, 0xFF0A2528, look = IconLook(tint = SendaTint.Coast), clockColor = ClockColor.Text,
        wallpaper = R.drawable.wallpaper_senda_coast,
    ),
    ThemePreset(
        R.string.theme_senda_sunset, FontChoice.Manrope, ClockStyle.Senda, 0xFFFFB877, IconStyle.Senda, TextColorChoice.Cream,
        LabelWeight.Normal, 0.12f, 0xFFD9694A, 0xFF1C0A18, look = IconLook(tint = SendaTint.Sunset), clockColor = ClockColor.Text,
        wallpaper = R.drawable.wallpaper_senda_sunset,
    ),
    ThemePreset(R.string.theme_original, FontChoice.Manrope, ClockStyle.Classic, null, IconStyle.Default, TextColorChoice.White, LabelWeight.Normal, 0.28f, 0xFF1D4A47, 0xFF0D1F1E),
    ThemePreset(R.string.theme_bubble, FontChoice.JosefinSans, ClockStyle.Puffy, 0xFF8EC9FF, IconStyle.Line, TextColorChoice.White, LabelWeight.Normal, 0.2f, 0xFFC9A27E, 0xFF7A5A3F, ClockTone.Alternate),
    ThemePreset(R.string.theme_sky, FontChoice.JosefinSans, ClockStyle.PuffyStacked, 0xFF8EC9FF, IconStyle.Line, TextColorChoice.White, LabelWeight.Medium, 0.3f, 0xFF2A7FB8, 0xFF0B2C47, ClockTone.Alternate, look = IconLook(color = IconColor.Theme, weight = IconWeight.Bold)),
    ThemePreset(R.string.theme_stroke, FontChoice.WorkSans, ClockStyle.Feather, 0xFFF5F5F5, IconStyle.Outline, TextColorChoice.White, LabelWeight.Light, 0.5f, 0xFF4A5560, 0xFF12161A, look = IconLook(weight = IconWeight.Thin)),
    ThemePreset(R.string.theme_midnight, FontChoice.Sora, ClockStyle.Poster, 0xFF9CB4FF, IconStyle.Line, TextColorChoice.White, LabelWeight.Normal, 0.65f, 0xFF1C2340, 0xFF05070F, look = IconLook(shade = IconShade.Dark)),
    ThemePreset(R.string.theme_cloud, FontChoice.Nunito, ClockStyle.Groovy, 0xFFB9D8FF, IconStyle.Line, TextColorChoice.White, LabelWeight.Medium, 0.25f, 0xFF9DB6CC, 0xFF4C6076, look = IconLook(shade = IconShade.Light)),
    ThemePreset(R.string.theme_comic, FontChoice.Rubik, ClockStyle.Blocks, 0xFFF5E07A, IconStyle.Outline, TextColorChoice.White, LabelWeight.Bold, 0.4f, 0xFFC4503C, 0xFF3A1420, look = IconLook(weight = IconWeight.Bold, filled = true)),
    ThemePreset(R.string.theme_mint, FontChoice.Quicksand, ClockStyle.Raised, 0xFF7FE0B5, IconStyle.Line, TextColorChoice.White, LabelWeight.Medium, 0.35f, 0xFF3E8E74, 0xFF12332A, look = IconLook(color = IconColor.Theme, shade = IconShade.Light)),
    ThemePreset(R.string.theme_ember, FontChoice.SpaceGrotesk, ClockStyle.Digital, 0xFFF2B880, IconStyle.Line, TextColorChoice.Cream, LabelWeight.Normal, 0.6f, 0xFF4B2C1C, 0xFF120A07, look = IconLook(color = IconColor.Theme, shade = IconShade.Dark)),
    ThemePreset(R.string.theme_bubblegum, FontChoice.Quicksand, ClockStyle.BubbleStacked, 0xFFF48FB1, IconStyle.Squircle, TextColorChoice.White, LabelWeight.Medium, 0.25f, 0xFFF2B6CC, 0xFF8E4D6A),
    ThemePreset(R.string.theme_neon, FontChoice.Urbanist, ClockStyle.Neon, 0xFFC5A3FF, IconStyle.Glyph, TextColorChoice.White, LabelWeight.Light, 0.7f, 0xFF231A3A, 0xFF07050D),
    ThemePreset(R.string.theme_orbit, FontChoice.Sora, ClockStyle.Ring, 0xFF7FE0C9, IconStyle.Themed, TextColorChoice.White, LabelWeight.Normal, 0.45f, 0xFF1B4A45, 0xFF081816),
    ThemePreset(R.string.theme_night, FontChoice.JosefinSans, ClockStyle.DayName, 0xFFF5F5F5, IconStyle.Glyph, TextColorChoice.White, LabelWeight.Light, 0.62f, 0xFF3A3A3A, 0xFF0E0E0E),
    ThemePreset(R.string.theme_pastel, FontChoice.Quicksand, ClockStyle.Duo, 0xFFF48FB1, IconStyle.Themed, TextColorChoice.White, LabelWeight.Medium, 0.3f, 0xFF9A5D78, 0xFF5A344E),
    ThemePreset(R.string.theme_forest, FontChoice.Lexend, ClockStyle.Stacked, 0xFF7FE0B5, IconStyle.Squircle, TextColorChoice.Cream, LabelWeight.Normal, 0.4f, 0xFF2F5D45, 0xFF0F2419),
    ThemePreset(R.string.theme_ocean, FontChoice.Urbanist, ClockStyle.Thin, 0xFF8EC9FF, IconStyle.Themed, TextColorChoice.White, LabelWeight.Light, 0.35f, 0xFF1F5E8C, 0xFF0A1D2E),
    ThemePreset(R.string.theme_retro, FontChoice.JetBrainsMono, ClockStyle.Pill, 0xFFF5E07A, IconStyle.Grayscale, TextColorChoice.Cream, LabelWeight.Medium, 0.5f, 0xFF5A4B2A, 0xFF1E1A10),
    ThemePreset(R.string.theme_editorial, FontChoice.Playfair, ClockStyle.DateFirst, 0xFFF2B880, IconStyle.Default, TextColorChoice.Cream, LabelWeight.Normal, 0.45f, 0xFF4A3426, 0xFF160F0A),
    ThemePreset(R.string.theme_sunset, FontChoice.Comfortaa, ClockStyle.Split, 0xFFFF8A7A, IconStyle.Themed, TextColorChoice.White, LabelWeight.Bold, 0.3f, 0xFFE0785F, 0xFF4A1F2E),
    ThemePreset(R.string.theme_dots, FontChoice.Poppins, ClockStyle.Bold, 0xFFC5A3FF, IconStyle.Dot, TextColorChoice.White, LabelWeight.Medium, 0.5f, 0xFF3E2F63, 0xFF120D1F),
    ThemePreset(R.string.theme_linen, FontChoice.WorkSans, ClockStyle.Airy, 0xFF7C8CFF, IconStyle.Glyph, TextColorChoice.Dark, LabelWeight.Normal, 0f, 0xFFF1ECE4, 0xFFD9D0C3),
)

@Composable
fun ThemesSheet(settings: Settings, viewModel: LauncherViewModel, actions: SystemActions) {
    val haptics = LocalHaptics.current
    val now = remember { LocalDateTime.now() }
    Text(stringResource(R.string.sheet_themes_title), fontSize = 26.sp, fontWeight = FontWeight.Medium)
    Text(
        stringResource(R.string.themes_hint),
        fontSize = 13.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
    )
    var tapped by remember { mutableStateOf<ThemePreset?>(null) }
    val current = tapped ?: ThemePresets.firstOrNull { it.applyTo(settings) == settings }
    val scroll = rememberScrollState()
    Column(Modifier.verticalScroll(scroll)) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        items(ThemePresets) { preset ->
            val selected = preset.applyTo(settings) == settings
            ThemeCard(preset, settings, selected, now) {
                haptics?.click()
                tapped = preset
                viewModel.applyTheme(preset)
            }
        }
    }
    AutoThemeRow(settings.autoTheme) {
        haptics?.click()
        tapped = null
        viewModel.setAutoTheme(it)
    }
    if (settings.autoTheme) {
        ChipRow(listOf(AutoBy.Hour to R.string.auto_by_hour, AutoBy.Phone to R.string.auto_by_phone), settings.autoBy) {
            haptics?.click()
            viewModel.setAutoBy(it)
        }
    }
    // With the automatic theme Senda draws the picture itself.
    if (!settings.autoTheme) WallpaperChoice(current?.wallpaper, actions, scroll)
    }
}

@Composable
private fun AutoThemeRow(checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .padding(top = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .toggleable(checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(stringResource(R.string.auto_theme), fontSize = 17.sp)
            Text(stringResource(R.string.auto_theme_hint), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

private enum class WallpaperPick { Keep, Theme, Other }

/** The picture behind the home screen, apart from the theme: choosing a theme never changes it. */
@Composable
private fun WallpaperChoice(themePicture: Int?, actions: SystemActions, scroll: ScrollState) {
    val haptics = LocalHaptics.current
    var pick by remember(themePicture) { mutableStateOf(WallpaperPick.Keep) }
    // The button that appears can be below the edge of a small screen.
    LaunchedEffect(scroll.maxValue) { if (pick != WallpaperPick.Keep) scroll.animateScrollTo(scroll.maxValue) }
    Text(
        stringResource(R.string.theme_wallpaper),
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 20.dp, bottom = 4.dp),
    )
    listOfNotNull(
        Triple(WallpaperPick.Keep, R.string.theme_wallpaper_keep, R.string.theme_wallpaper_keep_hint),
        themePicture?.let { Triple(WallpaperPick.Theme, R.string.theme_wallpaper_theme, R.string.theme_wallpaper_theme_hint) },
        Triple(WallpaperPick.Other, R.string.theme_wallpaper_other, R.string.theme_wallpaper_other_hint),
    ).forEach { (value, title, hint) ->
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .selectable(pick == value, role = Role.RadioButton) { haptics?.tick(); pick = value }
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = pick == value, onClick = null, modifier = Modifier.padding(horizontal = 12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(title), fontSize = 17.sp)
                Text(stringResource(hint), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    if (pick != WallpaperPick.Keep) {
        Button(
            onClick = {
                haptics?.click()
                if (pick == WallpaperPick.Theme && themePicture != null) actions.setWallpaper(themePicture) else actions.pickWallpaper()
            },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) { Text(stringResource(R.string.theme_wallpaper_apply)) }
    }
}

@Composable
private fun ThemeCard(preset: ThemePreset, settings: Settings, selected: Boolean, now: LocalDateTime, onApply: () -> Unit) {
    val family = remember(preset.font) { preset.font.toFontFamily() }
    val accent = preset.accent?.let { Color(it) } ?: MaterialTheme.colorScheme.primary
    val text = preset.textColor.color(accent)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .width(150.dp)
                .height(270.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Brush.verticalGradient(listOf(Color(preset.previewTop), Color(preset.previewBottom))))
                .border(
                    BorderStroke(3.dp, if (selected) MaterialTheme.colorScheme.primary else Color.Transparent),
                    RoundedCornerShape(26.dp),
                )
                .clickable(onClick = onApply),
        ) {
            preset.wallpaper?.let { WallpaperSample(it, Modifier.fillMaxSize()) }
            Box(Modifier.fillMaxSize().padding(14.dp)) {
            MaterialTheme(colorScheme = MaterialTheme.colorScheme.copy(primary = accent, onPrimary = Color(0xFF161616))) {
                CompositionLocalProvider(
                    LocalContentColor provides text,
                    // The clock as the theme leaves it, not with the tones in use now.
                    LocalSettings provides preset.applyTo(settings),
                    LocalTextStyle provides TextStyle(fontFamily = family, color = text),
                ) {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Bottom) {
                        ClockText(preset.clock, now, scale = 0.34f)
                        Spacer(Modifier.height(10.dp))
                        listOf(R.string.sample_camera, R.string.sample_music, R.string.sample_maps, R.string.sample_notes).map { stringResource(it) }.let { listOf("WhatsApp") + it }.forEach { name ->
                            Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                PresetIcon(preset.icons, preset.look, accent, text)
                                Spacer(Modifier.width(8.dp))
                                Text(name, fontSize = 11.sp, fontWeight = preset.weight.toFontWeight(), fontFamily = family, color = text)
                            }
                        }
                    }
                }
            }
            }
        }
        Text(
            stringResource(preset.name),
            fontSize = 14.sp,
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun PresetIcon(style: IconStyle, look: IconLook, accent: Color, text: Color) {
    val modifier = Modifier.size(16.dp)
    when (style) {
        IconStyle.Dot -> Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
        }
        IconStyle.Glyph -> Box(modifier.border(BorderStroke(1.5.dp, text), RoundedCornerShape(5.dp)))
        IconStyle.Squircle -> Box(modifier.clip(RoundedCornerShape(5.dp)).background(accent))
        IconStyle.Inverted -> Box(modifier.clip(CircleShape).background(Color(0xFF161616)), contentAlignment = Alignment.Center) {
            Box(Modifier.size(8.dp).clip(RoundedCornerShape(3.dp)).background(accent))
        }
        IconStyle.Line -> {
            val circle = when (look.shade) {
                IconShade.Vivid -> accent
                IconShade.Light -> lerp(accent, Color.White, 0.75f)
                IconShade.Dark -> lerp(accent, Color.Black, 0.75f)
            }
            val ink = if (look.shade == IconShade.Dark) accent else Color(0xFF1B1A17)
            Box(modifier.clip(CircleShape).background(circle).padding(4.dp).border(BorderStroke(1.5.dp, ink), RoundedCornerShape(3.dp)))
        }
        IconStyle.Outline -> Box(
            modifier
                .padding(1.dp)
                .background(if (look.filled) text.copy(alpha = 0.38f) else Color.Transparent, RoundedCornerShape(4.dp))
                .border(BorderStroke(if (look.weight == IconWeight.Bold) 2.dp else 1.dp, text), RoundedCornerShape(4.dp))
        )
        IconStyle.Themed -> Box(modifier.clip(CircleShape).background(accent))
        IconStyle.Senda -> Box(modifier.clip(CircleShape).background(Color(look.tint.circle)), contentAlignment = Alignment.Center) {
            Box(Modifier.size(8.dp).border(BorderStroke(1.2.dp, Color(look.tint.line)), RoundedCornerShape(2.5.dp)))
            Box(Modifier.size(3.dp).clip(CircleShape).background(Color(look.tint.detail)))
        }
        IconStyle.Grayscale -> Box(modifier.clip(CircleShape).background(Color(0xFF9E9E9E)))
        IconStyle.None -> Unit
        else -> Box(
            modifier.clip(CircleShape).background(
                Brush.linearGradient(listOf(Color(0xFF4CAF50), Color(0xFF2196F3), Color(0xFFFF9800)))
            )
        )
    }
}

