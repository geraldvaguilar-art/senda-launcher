package app.senda.launcher.ui

import android.os.Build
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.ExperimentalTextApi
import app.senda.launcher.data.FontChoice
import app.senda.launcher.data.TextColorChoice
import java.io.File
import app.senda.launcher.data.Settings

val Sand = Color(0xFFF3EBDD)
val Ember = Color(0xFFF2B880)
val Pine = Color(0xFF123C3A)

/** The colour of the texts on the home screen. */
fun TextColorChoice.color(accent: Color): Color = when (this) {
    TextColorChoice.White -> Color.White
    TextColorChoice.Cream -> Sand
    TextColorChoice.Accent -> accent
    TextColorChoice.Dark -> Color(0xFF151515)
    TextColorChoice.Green -> Color(0xFF0F3833)
}

val LocalSettings = staticCompositionLocalOf { Settings() }

@OptIn(ExperimentalTextApi::class)
fun fontFamilyFor(font: FontChoice, customPath: String?): FontFamily {
    if (font == FontChoice.Custom) {
        val file = customPath?.let { File(it) }?.takeIf { it.exists() } ?: return FontFamily.Default
        return runCatching { FontFamily(Font(file)) }.getOrDefault(FontFamily.Default)
    }
    return font.toFontFamily()
}

fun FontChoice.toFontFamily(): FontFamily {
    if (regular == null) return FontFamily.Default
    return FontFamily(
        listOfNotNull(
            light?.let { Font(it, FontWeight.Light) },
            Font(regular, FontWeight.Normal),
            medium?.let { Font(it, FontWeight.Medium) },
            bold?.let { Font(it, FontWeight.Bold) },
            bold?.let { Font(it, FontWeight.SemiBold) },
        )
    )
}

private fun TextStyle.withFamily(family: FontFamily) = copy(fontFamily = family)

private fun typographyFor(family: FontFamily): Typography {
    val t = Typography()
    return Typography(
        displayLarge = t.displayLarge.withFamily(family),
        displayMedium = t.displayMedium.withFamily(family),
        displaySmall = t.displaySmall.withFamily(family),
        headlineLarge = t.headlineLarge.withFamily(family),
        headlineMedium = t.headlineMedium.withFamily(family),
        headlineSmall = t.headlineSmall.withFamily(family),
        titleLarge = t.titleLarge.withFamily(family),
        titleMedium = t.titleMedium.withFamily(family),
        titleSmall = t.titleSmall.withFamily(family),
        bodyLarge = t.bodyLarge.withFamily(family),
        bodyMedium = t.bodyMedium.withFamily(family),
        bodySmall = t.bodySmall.withFamily(family),
        labelLarge = t.labelLarge.withFamily(family),
        labelMedium = t.labelMedium.withFamily(family),
        labelSmall = t.labelSmall.withFamily(family),
    )
}

/** Inside, a dark accent is lighter: the panels and the settings are dark whatever the theme. */
@Composable
fun OnDarkPanel(content: @Composable () -> Unit) {
    val base = MaterialTheme.colorScheme
    val style = LocalTextStyle.current
    val colors = if (base.primary.luminance() >= 0.18f) base else {
        base.copy(primary = lerp(base.primary, Color.White, 0.38f), onPrimary = Color(0xFF161616))
    }
    // Always wrapped, even with the same colours: otherwise changing the theme would restart the content.
    MaterialTheme(colorScheme = colors, typography = MaterialTheme.typography) {
        CompositionLocalProvider(LocalTextStyle provides style, content = content)
    }
}

@Composable
fun SendaTheme(settings: Settings, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val base = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicDarkColorScheme(context)
    } else {
        darkColorScheme(primary = Ember, onPrimary = Pine, surface = Pine, onSurface = Sand)
    }
    val colors = settings.accentArgb?.let { argb ->
        val accent = Color(argb)
        // White on the few accents too dark for black, such as the one of the light Senda theme.
        val onAccent = if (accent.luminance() < 0.18f) Color.White else Color(0xFF161616)
        base.copy(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accent,
            onPrimaryContainer = onAccent,
            // Selected chips and the empty part of the sliders, in a dark tone of the same colour.
            secondaryContainer = lerp(accent, Color.Black, 0.55f),
            onSecondaryContainer = Color.White,
        )
    } ?: base
    val family = remember(settings.font, settings.customFontPath) {
        fontFamilyFor(settings.font, settings.customFontPath)
    }
    val textColor = settings.textColor.color(colors.primary)
    val shadowColor = if (settings.textColor.isDark) {
        Color.White.copy(alpha = 0.35f)
    } else {
        Color.Black.copy(alpha = 0.45f)
    }
    val typography = remember(family) { typographyFor(family) }
    val density = LocalDensity.current

    MaterialTheme(colorScheme = colors, typography = typography) {
        // Texts float over the wallpaper: a soft shadow keeps them readable on light pictures.
        CompositionLocalProvider(
            LocalSettings provides settings,
            LocalDensity provides Density(density.density, density.fontScale * settings.textScale),
            LocalContentColor provides textColor,
            LocalTextStyle provides typography.bodyLarge.copy(
                shadow = Shadow(shadowColor, Offset(0f, 2f), 6f)
            ),
            LocalHaptics provides rememberHaptics(settings.haptics),
        ) {
            content()
        }
    }
}
