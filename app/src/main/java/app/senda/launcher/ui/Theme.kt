package app.senda.launcher.ui

import android.os.Build
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext

val Sand = Color(0xFFF3EBDD)
val Ember = Color(0xFFF2B880)
val Pine = Color(0xFF123C3A)

@Composable
fun SendaTheme(content: @Composable () -> Unit) {
    val colors = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicDarkColorScheme(LocalContext.current)
    } else {
        darkColorScheme(primary = Ember, onPrimary = Pine, surface = Pine, onSurface = Sand)
    }
    MaterialTheme(colorScheme = colors) {
        // Texts float over the wallpaper: a soft shadow keeps them readable on light pictures.
        CompositionLocalProvider(
            LocalContentColor provides Color.White,
            LocalTextStyle provides LocalTextStyle.current.copy(
                shadow = Shadow(Color.Black.copy(alpha = 0.45f), Offset(0f, 2f), 6f)
            ),
        ) {
            content()
        }
    }
}
