package app.senda.launcher.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.senda.launcher.R
import app.senda.launcher.data.ClockStyle
import app.senda.launcher.data.ClockTone
import app.senda.launcher.data.FontChoice
import app.senda.launcher.data.IconStyle
import app.senda.launcher.data.LabelWeight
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
) {
    fun applyTo(s: Settings) = s.copy(
        font = font, clockStyle = clock, clockTone = tone, accentArgb = accent, iconStyle = icons,
        textColor = textColor, labelWeight = weight, dimming = dimming,
    )
}

val ThemePresets = listOf(
    ThemePreset(R.string.theme_senda, FontChoice.Manrope, ClockStyle.Classic, null, IconStyle.Default, TextColorChoice.White, LabelWeight.Normal, 0.28f, 0xFF1D4A47, 0xFF0D1F1E),
    ThemePreset(R.string.theme_bubble, FontChoice.JosefinSans, ClockStyle.Puffy, 0xFF8EC9FF, IconStyle.Line, TextColorChoice.White, LabelWeight.Normal, 0.2f, 0xFFC9A27E, 0xFF7A5A3F, ClockTone.Alternate),
    ThemePreset(R.string.theme_bubblegum, FontChoice.Quicksand, ClockStyle.BubbleStacked, 0xFFF48FB1, IconStyle.Squircle, TextColorChoice.White, LabelWeight.Medium, 0.25f, 0xFFF2B6CC, 0xFF8E4D6A),
    ThemePreset(R.string.theme_neon, FontChoice.Urbanist, ClockStyle.Neon, 0xFFC5A3FF, IconStyle.Glyph, TextColorChoice.White, LabelWeight.Light, 0.7f, 0xFF231A3A, 0xFF07050D),
    ThemePreset(R.string.theme_orbit, FontChoice.Sora, ClockStyle.Ring, 0xFF7FE0C9, IconStyle.Themed, TextColorChoice.White, LabelWeight.Normal, 0.45f, 0xFF1B4A45, 0xFF081816),
    ThemePreset(R.string.theme_night, FontChoice.JosefinSans, ClockStyle.DayName, 0xFFF5F5F5, IconStyle.Glyph, TextColorChoice.White, LabelWeight.Light, 0.62f, 0xFF3A3A3A, 0xFF0E0E0E),
    ThemePreset(R.string.theme_pastel, FontChoice.Quicksand, ClockStyle.Duo, 0xFFF48FB1, IconStyle.Themed, TextColorChoice.White, LabelWeight.Medium, 0.3f, 0xFFF7C6D9, 0xFF9C6B8E),
    ThemePreset(R.string.theme_forest, FontChoice.Lexend, ClockStyle.Stacked, 0xFF7FE0B5, IconStyle.Squircle, TextColorChoice.Cream, LabelWeight.Normal, 0.4f, 0xFF2F5D45, 0xFF0F2419),
    ThemePreset(R.string.theme_ocean, FontChoice.Urbanist, ClockStyle.Thin, 0xFF8EC9FF, IconStyle.Inverted, TextColorChoice.White, LabelWeight.Light, 0.35f, 0xFF1F5E8C, 0xFF0A1D2E),
    ThemePreset(R.string.theme_retro, FontChoice.JetBrainsMono, ClockStyle.Pill, 0xFFF5E07A, IconStyle.Grayscale, TextColorChoice.Cream, LabelWeight.Medium, 0.5f, 0xFF5A4B2A, 0xFF1E1A10),
    ThemePreset(R.string.theme_editorial, FontChoice.Playfair, ClockStyle.DateFirst, 0xFFF2B880, IconStyle.Default, TextColorChoice.Cream, LabelWeight.Normal, 0.45f, 0xFF4A3426, 0xFF160F0A),
    ThemePreset(R.string.theme_sunset, FontChoice.Comfortaa, ClockStyle.Split, 0xFFFF8A7A, IconStyle.Themed, TextColorChoice.White, LabelWeight.Bold, 0.3f, 0xFFE0785F, 0xFF4A1F2E),
    ThemePreset(R.string.theme_dots, FontChoice.Poppins, ClockStyle.Bold, 0xFFC5A3FF, IconStyle.Dot, TextColorChoice.White, LabelWeight.Medium, 0.5f, 0xFF3E2F63, 0xFF120D1F),
    ThemePreset(R.string.theme_linen, FontChoice.WorkSans, ClockStyle.Airy, 0xFF7C8CFF, IconStyle.Glyph, TextColorChoice.Dark, LabelWeight.Normal, 0f, 0xFFF1ECE4, 0xFFD9D0C3),
)

@Composable
fun ThemesSheet(settings: Settings, viewModel: LauncherViewModel) {
    val haptics = LocalHaptics.current
    val now = remember { LocalDateTime.now() }
    Text(stringResource(R.string.sheet_themes_title), fontSize = 26.sp, fontWeight = FontWeight.Medium)
    Text(
        stringResource(R.string.themes_hint),
        fontSize = 13.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        items(ThemePresets) { preset ->
            val selected = preset.applyTo(settings) == settings
            ThemeCard(preset, selected, now) {
                haptics?.click()
                viewModel.updateSettings { preset.applyTo(it) }
            }
        }
    }
}

@Composable
private fun ThemeCard(preset: ThemePreset, selected: Boolean, now: LocalDateTime, onApply: () -> Unit) {
    val family = remember(preset.font) { preset.font.toFontFamily() }
    val accent = preset.accent?.let { Color(it) } ?: MaterialTheme.colorScheme.primary
    val text = when (preset.textColor) {
        TextColorChoice.White -> Color.White
        TextColorChoice.Cream -> Sand
        TextColorChoice.Accent -> accent
        TextColorChoice.Dark -> Color(0xFF151515)
    }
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
                .clickable(onClick = onApply)
                .padding(14.dp),
        ) {
            MaterialTheme(colorScheme = MaterialTheme.colorScheme.copy(primary = accent, onPrimary = Color(0xFF161616))) {
                CompositionLocalProvider(
                    LocalContentColor provides text,
                    LocalTextStyle provides TextStyle(fontFamily = family, color = text),
                ) {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Bottom) {
                        ClockText(preset.clock, now, scale = 0.34f)
                        Spacer(Modifier.height(10.dp))
                        listOf(R.string.sample_camera, R.string.sample_music, R.string.sample_maps, R.string.sample_notes).map { stringResource(it) }.let { listOf("WhatsApp") + it }.forEach { name ->
                            Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                PresetIcon(preset.icons, accent, text)
                                Spacer(Modifier.width(8.dp))
                                Text(name, fontSize = 11.sp, fontWeight = preset.weight.toFontWeight(), fontFamily = family, color = text)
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
private fun PresetIcon(style: IconStyle, accent: Color, text: Color) {
    val modifier = Modifier.size(16.dp)
    when (style) {
        IconStyle.Dot -> Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
        }
        IconStyle.Glyph -> Box(modifier.border(BorderStroke(1.5.dp, text), RoundedCornerShape(5.dp)))
        IconStyle.Squircle -> Box(modifier.clip(RoundedCornerShape(5.dp)).background(accent.copy(alpha = 0.6f)))
        IconStyle.Inverted -> Box(modifier.clip(CircleShape).background(accent))
        IconStyle.Line -> Box(modifier.clip(CircleShape).background(accent).padding(4.dp).border(BorderStroke(1.5.dp, Color(0xFF1B1A17)), RoundedCornerShape(3.dp)))
        IconStyle.Themed -> Box(modifier.clip(CircleShape).background(accent.copy(alpha = 0.55f)))
        IconStyle.Grayscale -> Box(modifier.clip(CircleShape).background(Color(0xFF9E9E9E)))
        IconStyle.None -> Unit
        else -> Box(
            modifier.clip(CircleShape).background(
                Brush.linearGradient(listOf(Color(0xFF4CAF50), Color(0xFF2196F3), Color(0xFFFF9800)))
            )
        )
    }
}

