package app.senda.launcher.ui

import android.app.WallpaperManager
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import app.senda.launcher.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Opens the system's own screen to set one of Senda's pictures as the wallpaper. The person confirms
 * it there, and Senda needs no permission. Returns false if the phone has nothing that can do it.
 */
fun Context.offerWallpaper(@DrawableRes picture: Int): Boolean = runCatching {
    val file = File(cacheDir, "wallpapers/${resources.getResourceEntryName(picture)}.webp")
    file.parentFile?.mkdirs()
    resources.openRawResource(picture).use { input -> file.outputStream().use { input.copyTo(it) } }
    val uri = FileProvider.getUriForFile(this, "$packageName.files", file)
    fun open(intent: Intent) = runCatching { startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
    val crop = runCatching { WallpaperManager.getInstance(this).getCropAndSetWallpaperIntent(uri) }.getOrNull()
    if (crop != null && open(crop.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))) return@runCatching true
    // Phones without that screen: the "use picture as" list, where their gallery offers the wallpaper.
    val use = Intent(Intent.ACTION_ATTACH_DATA).setDataAndType(uri, "image/webp").putExtra("mimeType", "image/webp")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    use.clipData = ClipData.newRawUri(null, uri)
    if (use.resolveActivity(packageManager) == null) return@runCatching false
    open(Intent.createChooser(use, null).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
}.getOrDefault(false)

/** A small copy of a wallpaper, for the samples. */
@Composable
fun WallpaperSample(@DrawableRes picture: Int, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val image = remember(picture) {
        BitmapFactory.decodeResource(context.resources, picture, BitmapFactory.Options().apply { inSampleSize = 4 })?.asImageBitmap()
    }
    if (image != null) Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
}

/** The picture of the automatic theme, drawn over the wallpaper of the phone, which stays as it is. */
@Composable
fun AutoBackground(dark: Boolean) {
    val context = LocalContext.current
    val preset = autoPreset(dark)
    val picture by produceState<ImageBitmap?>(null, dark) {
        value = withContext(Dispatchers.IO) {
            val options = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.HARDWARE }
            preset.wallpaper?.let { BitmapFactory.decodeResource(context.resources, it, options)?.asImageBitmap() }
        }
    }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(preset.previewTop), Color(preset.previewBottom))))) {
        Crossfade(picture, label = "autoBackground") { image ->
            if (image != null) Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}

/**
 * Asked once, the first time Senda is opened. The first sample is a hole in the dark layer: it shows
 * the real wallpaper of the phone, which apps cannot read without a permission.
 */
@Composable
fun WallpaperQuestion(onKeep: () -> Unit, onSenda: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .background(Color(0xFF0A1513).copy(alpha = 0.88f))
            .verticalScroll(rememberScrollState())
            .safeDrawingPadding()
            .padding(horizontal = 28.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(R.string.first_wallpaper_title), fontSize = 27.sp, lineHeight = 34.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, color = Color.White)
        Spacer(Modifier.height(28.dp))
        Row(Modifier.widthIn(max = 420.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            val radius = 26.dp
            WallpaperOption(stringResource(R.string.first_wallpaper_mine), onKeep, Modifier.weight(1f)) {
                Box(Modifier.fillMaxSize().drawBehind {
                    drawRoundRect(Color.Black, cornerRadius = CornerRadius(radius.toPx()), blendMode = BlendMode.Clear)
                })
            }
            WallpaperOption(stringResource(R.string.first_wallpaper_senda), onSenda, Modifier.weight(1f)) {
                WallpaperSample(R.drawable.wallpaper_senda_dark, Modifier.fillMaxSize().clip(RoundedCornerShape(radius)))
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(
            stringResource(R.string.first_wallpaper_hint),
            fontSize = 14.sp, lineHeight = 19.sp, textAlign = TextAlign.Center, color = Color.White.copy(alpha = 0.75f),
        )
    }
}

@Composable
private fun WallpaperOption(label: String, onClick: () -> Unit, modifier: Modifier, picture: @Composable () -> Unit) {
    val haptics = LocalHaptics.current
    Column(
        modifier.clip(RoundedCornerShape(26.dp)).clickable(role = Role.Button) { haptics?.click(); onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.aspectRatio(0.56f).border(2.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(26.dp))) { picture() }
        Text(label, fontSize = 17.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, color = Color.White, modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp))
    }
}
