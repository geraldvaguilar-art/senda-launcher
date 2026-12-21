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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import app.senda.launcher.data.FontChoice
import app.senda.launcher.data.Settings

val Sand = Color(0xFFF3EBDD)
val Ember = Color(0xFFF2B880)
val Pine = Color(0xFF123C3A)

val LocalSettings = staticCompositionLocalOf { Settings() }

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

@Composable
fun SendaTheme(settings: Settings, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val base = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicDarkColorScheme(context)
    } else {
        darkColorScheme(primary = Ember, onPrimary = Pine, surface = Pine, onSurface = Sand)
    }
    val colors = settings.accent.argb?.let { argb ->
        val accent = Color(argb)
        base.copy(
            primary = accent,
            onPrimary = Color(0xFF161616),
            primaryContainer = accent,
            onPrimaryContainer = Color(0xFF161616),
        )
    } ?: base
    val family = remember(settings.font) { settings.font.toFontFamily() }
    val typography = remember(family) { typographyFor(family) }
    val density = LocalDensity.current

    MaterialTheme(colorScheme = colors, typography = typography) {
        // Texts float over the wallpaper: a soft shadow keeps them readable on light pictures.
        CompositionLocalProvider(
            LocalSettings provides settings,
            LocalDensity provides Density(density.density, density.fontScale * settings.textScale),
            LocalContentColor provides Color.White,
            LocalTextStyle provides typography.bodyLarge.copy(
                shadow = Shadow(Color.Black.copy(alpha = 0.45f), Offset(0f, 2f), 6f)
            ),
            LocalHaptics provides rememberHaptics(settings.haptics),
        ) {
            content()
        }
    }
}
