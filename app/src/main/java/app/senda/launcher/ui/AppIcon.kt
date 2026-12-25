package app.senda.launcher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.senda.launcher.data.AppInfo
import app.senda.launcher.data.AppRepository
import app.senda.launcher.data.IconRenderer

/** Icons are rendered once at this size and reused everywhere. */
private val IconRenderSize = 56.dp

@Composable
fun rememberIconConfig(): AppRepository.IconConfig {
    val settings = LocalSettings.current
    val colors = IconRenderer.Colors(
        glyph = MaterialTheme.colorScheme.onPrimaryContainer.toArgb(),
        background = MaterialTheme.colorScheme.primaryContainer.toArgb(),
        accent = MaterialTheme.colorScheme.primary.toArgb(),
        onAccent = MaterialTheme.colorScheme.onPrimary.toArgb(),
        text = LocalContentColor.current.toArgb(),
    )
    return remember(settings.iconStyle, settings.iconLook, settings.iconPack, colors) {
        AppRepository.IconConfig(settings.iconStyle, settings.iconLook, settings.iconPack, colors)
    }
}

@Composable
fun AppIcon(app: AppInfo, viewModel: LauncherViewModel, size: Dp, modifier: Modifier = Modifier) {
    val px = with(LocalDensity.current) { IconRenderSize.roundToPx() }
    val config = rememberIconConfig()
    val bitmap: ImageBitmap? by produceState(viewModel.cachedIcon(app, config), app, config) {
        value = viewModel.cachedIcon(app, config) ?: viewModel.loadIcon(app, px, config)
    }
    val icon = bitmap
    val size = size * LocalSettings.current.iconScale
    if (icon != null) {
        Image(icon, contentDescription = null, modifier = modifier.size(size))
    } else {
        Box(
            modifier.size(size).clip(CircleShape).background(LocalContentColor.current.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(app.label.take(1).uppercase(), fontSize = (size.value * 0.42f).sp)
        }
    }
}
