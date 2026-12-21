package app.senda.launcher.data

import android.content.Context
import androidx.annotation.FontRes
import app.senda.launcher.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Fonts bundled with the app (all under the SIL Open Font License), plus the system one. */
enum class FontChoice(
    val title: String,
    @param:FontRes val light: Int?,
    @param:FontRes val regular: Int?,
    @param:FontRes val medium: Int?,
    @param:FontRes val bold: Int?,
) {
    System("Sistema", null, null, null, null),
    Manrope("Manrope", R.font.manrope_300, R.font.manrope_400, R.font.manrope_500, R.font.manrope_700),
    Inter("Inter", R.font.inter_300, R.font.inter_400, R.font.inter_500, R.font.inter_700),
    DmSans("DM Sans", R.font.dm_sans_300, R.font.dm_sans_400, R.font.dm_sans_500, R.font.dm_sans_700),
    Outfit("Outfit", R.font.outfit_300, R.font.outfit_400, R.font.outfit_500, R.font.outfit_700),
    SpaceGrotesk(
        "Space Grotesk",
        R.font.space_grotesk_300, R.font.space_grotesk_400, R.font.space_grotesk_500, R.font.space_grotesk_700,
    ),
    Nunito("Nunito", R.font.nunito_300, R.font.nunito_400, R.font.nunito_500, R.font.nunito_700),
    Lora("Lora", R.font.lora_400, R.font.lora_400, R.font.lora_500, R.font.lora_700),
    JetBrainsMono(
        "JetBrains Mono",
        R.font.jetbrains_mono_300, R.font.jetbrains_mono_400, R.font.jetbrains_mono_500, R.font.jetbrains_mono_700,
    ),
}

/** Accent colour of the launcher. [Wallpaper] follows the wallpaper on Android 12+. */
enum class AccentChoice(val argb: Long?) {
    Wallpaper(null),
    Ember(0xFFF2B880),
    Coral(0xFFFF8A7A),
    Rose(0xFFF48FB1),
    Lilac(0xFFC5A3FF),
    Sky(0xFF8EC9FF),
    Mint(0xFF7FE0B5),
    Lemon(0xFFF5E07A),
    Snow(0xFFF5F5F5),
}

enum class HapticLevel { Off, Soft, Medium, Strong }

enum class ClockStyle { Large, Compact, Hidden }

data class Settings(
    val font: FontChoice = FontChoice.Manrope,
    val accent: AccentChoice = AccentChoice.Wallpaper,
    val textScale: Float = 1f,
    val dimming: Float = 0.28f,
    val showIcons: Boolean = true,
    val showNotifications: Boolean = true,
    val haptics: HapticLevel = HapticLevel.Medium,
    val clockStyle: ClockStyle = ClockStyle.Large,
    val leftHanded: Boolean = false,
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("senda_settings", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<Settings> = _settings

    private inline fun <reified T : Enum<T>> enumPref(key: String, default: T): T =
        prefs.getString(key, null)?.let { name -> enumValues<T>().firstOrNull { it.name == name } } ?: default

    private fun read(): Settings {
        val d = Settings()
        return Settings(
            font = enumPref("font", d.font),
            accent = enumPref("accent", d.accent),
            textScale = prefs.getFloat("text_scale", d.textScale),
            dimming = prefs.getFloat("dimming", d.dimming),
            showIcons = prefs.getBoolean("show_icons", d.showIcons),
            showNotifications = prefs.getBoolean("show_notifications", d.showNotifications),
            haptics = enumPref("haptics", d.haptics),
            clockStyle = enumPref("clock_style", d.clockStyle),
            leftHanded = prefs.getBoolean("left_handed", d.leftHanded),
        )
    }

    fun update(transform: (Settings) -> Settings) {
        val s = transform(_settings.value)
        _settings.value = s
        prefs.edit()
            .putString("font", s.font.name)
            .putString("accent", s.accent.name)
            .putFloat("text_scale", s.textScale)
            .putFloat("dimming", s.dimming)
            .putBoolean("show_icons", s.showIcons)
            .putBoolean("show_notifications", s.showNotifications)
            .putString("haptics", s.haptics.name)
            .putString("clock_style", s.clockStyle.name)
            .putBoolean("left_handed", s.leftHanded)
            .apply()
    }
}
