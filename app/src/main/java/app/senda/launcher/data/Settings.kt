package app.senda.launcher.data

import android.content.Context
import androidx.annotation.FontRes
import app.senda.launcher.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONObject

/** Fonts bundled with the app (all under the SIL Open Font License), plus the system one. */
enum class FontChoice(
    val title: String,
    @param:FontRes val light: Int?,
    @param:FontRes val regular: Int?,
    @param:FontRes val medium: Int?,
    @param:FontRes val bold: Int?,
) {
    System("System", null, null, null, null),
    Custom("Tu fuente", null, null, null, null),
    JosefinSans("Josefin Sans", R.font.josefin_sans_300, R.font.josefin_sans_400, R.font.josefin_sans_500, R.font.josefin_sans_700),
    WorkSans("Work Sans", R.font.work_sans_300, R.font.work_sans_400, R.font.work_sans_500, R.font.work_sans_700),
    Poppins("Poppins", R.font.poppins_300, R.font.poppins_400, R.font.poppins_500, R.font.poppins_700),
    Quicksand("Quicksand", R.font.quicksand_300, R.font.quicksand_400, R.font.quicksand_500, R.font.quicksand_700),
    Comfortaa("Comfortaa", R.font.comfortaa_300, R.font.comfortaa_400, R.font.comfortaa_500, R.font.comfortaa_700),
    Montserrat("Montserrat", R.font.montserrat_300, R.font.montserrat_400, R.font.montserrat_500, R.font.montserrat_700),
    Raleway("Raleway", R.font.raleway_300, R.font.raleway_400, R.font.raleway_500, R.font.raleway_700),
    Lexend("Lexend", R.font.lexend_300, R.font.lexend_400, R.font.lexend_500, R.font.lexend_700),
    Urbanist("Urbanist", R.font.urbanist_300, R.font.urbanist_400, R.font.urbanist_500, R.font.urbanist_700),
    Sora("Sora", R.font.sora_300, R.font.sora_400, R.font.sora_500, R.font.sora_700),
    Rubik("Rubik", R.font.rubik_300, R.font.rubik_400, R.font.rubik_500, R.font.rubik_700),
    Playfair("Playfair Display", R.font.playfair_400, R.font.playfair_400, R.font.playfair_500, R.font.playfair_700),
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

/** Standard accent palette. The wallpaper colours are offered separately. */
val StandardAccents: List<Long> = listOf(
    0xFFF5F5F5, 0xFFFF8A7A, 0xFFF2B880, 0xFFF5E07A, 0xFFB5E86B,
    0xFF7FE0C9, 0xFF8EC9FF, 0xFF7C8CFF, 0xFFC5A3FF, 0xFFF48FB1,
)

enum class HapticLevel { Off, Soft, Medium, Strong }

/** Clock designs of the home screen. */
enum class ClockStyle {
    Senda,
    Puffy, PuffyStacked,
    Bubble, BubbleStacked, Classic, Bold, Stacked, Outline, Duo, Airy, DayName, Pill, Thin, DateFirst, Split,
    Neon, Ring, Words, Compact,
    Poster, PosterStacked, Elegant, Feather, FeatherStacked, Marquee, Blocks, Groovy, Digital, Pixel, Notebook,
    Raised, Steps, Tiles, DayScript, DayNote, DayPoster, Hidden,
}

/** Text: the clock uses the text colour. Theme: it takes the theme's accent colour. */
enum class ClockColor { Text, Theme }

/** One colour, a different colour on every other digit, or a different colour for the hours. */
enum class ClockTone { Solid, Alternate, Hours }

enum class TextColorChoice {
    White, Cream, Accent, Dark, Green;

    /** For light wallpapers. */
    val isDark: Boolean get() = this == Dark || this == Green
}

/**
 * Default: the app's own icon. Line: outline drawing on a circle in the app's colour. Themed: glyph on a tinted circle. Inverted: dark glyph on an accent
 * circle. Outline: outline drawing in the text colour, without a circle. Glyph: only the glyph in the text colour. Squircle: glyph on a tinted rounded square.
 * Senda: light drawing with one detail in another colour on a dark circle. Grayscale: the original icon without colour. Dot: a small accent dot instead of an icon.
 */
enum class IconStyle { Default, Senda, Line, Outline, Themed, Inverted, Glyph, Squircle, Grayscale, Dot, Pack, None }

/** The circle behind a line drawing: each app's own colour, or the theme's accent for all. */
enum class IconColor { App, Theme }

enum class IconShade { Light, Vivid, Dark }

enum class IconWeight { Thin, Normal, Bold }

/** The colours of the Senda style: one set for each of Senda's own themes. */
enum class SendaTint(val circle: Int, val line: Int, val detail: Int) {
    Forest(0xFF0F3833.toInt(), 0xFFF5EFE2.toInt(), 0xFFF59C62.toInt()),
    Night(0xFF18233F.toInt(), 0xFFEEF0F8.toInt(), 0xFFA9BBF5.toInt()),
    Coast(0xFF0C3247.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFD27A.toInt()),
    Sunset(0xFF3A1730.toInt(), 0xFFFFF1E0.toInt(), 0xFFFFB877.toInt()),
}

/** The options of the drawn styles. Color and shade are for Line, filled is for Outline and tint is for Senda. */
data class IconLook(
    val color: IconColor = IconColor.App,
    val shade: IconShade = IconShade.Vivid,
    val weight: IconWeight = IconWeight.Normal,
    val filled: Boolean = false,
    val tint: SendaTint = SendaTint.Forest,
)

/** What decides between the light and the night theme: the hour, or the dark mode of the phone. */
enum class AutoBy { Hour, Phone }

enum class LabelWeight { Light, Normal, Medium, Bold }

data class Settings(
    val font: FontChoice = FontChoice.Manrope,
    val customFontPath: String? = null,
    /** null: follow the wallpaper (Android 12+) or the default accent. */
    val accentArgb: Long? = null,
    val textColor: TextColorChoice = TextColorChoice.White,
    val textScale: Float = 1f,
    val dimming: Float = 0.28f,
    val iconStyle: IconStyle = IconStyle.Default,
    val iconLook: IconLook = IconLook(),
    val iconPack: String? = null,
    val iconScale: Float = 1f,
    val labelWeight: LabelWeight = LabelWeight.Normal,
    val showNotifications: Boolean = true,
    val haptics: HapticLevel = HapticLevel.Medium,
    val clockStyle: ClockStyle = ClockStyle.Classic,
    val clockColor: ClockColor = ClockColor.Text,
    val clockTone: ClockTone = ClockTone.Solid,
    val showDate: Boolean = true,
    val showBattery: Boolean = true,
    val showNextEvent: Boolean = false,
    val showMusic: Boolean = true,
    val leftHanded: Boolean = false,
    val sortByUse: Boolean = true,
    val rotate: Boolean = false,
    /** The light or the night Senda theme, as [autoBy] says, on a picture drawn by Senda. */
    val autoTheme: Boolean = false,
    val autoBy: AutoBy = AutoBy.Hour,
    /** Which of the two is on now. Only means something with [autoTheme]. */
    val autoDark: Boolean = false,
) {
    val showIcons: Boolean get() = iconStyle != IconStyle.None
}

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("senda_settings", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<Settings> = _settings

    /** True when nothing has ever been saved. */
    val untouched: Boolean get() = prefs.all.isEmpty()

    private inline fun <reified T : Enum<T>> enumPref(key: String, default: T): T =
        prefs.getString(key, null)?.let { name -> enumValues<T>().firstOrNull { it.name == name } } ?: default

    private fun read(): Settings {
        val d = Settings()
        val legacyIcons = if (prefs.getBoolean("show_icons", true)) d.iconStyle else IconStyle.None
        return Settings(
            font = enumPref("font", d.font),
            customFontPath = prefs.getString(CUSTOM_FONT, null),
            accentArgb = prefs.getLong("accent_argb", 0L).takeIf { it != 0L },
            textColor = enumPref("text_color", d.textColor),
            textScale = prefs.getFloat("text_scale", d.textScale),
            dimming = prefs.getFloat("dimming", d.dimming),
            iconStyle = enumPref("icon_style", legacyIcons),
            iconLook = IconLook(
                color = enumPref("icon_color", d.iconLook.color),
                shade = enumPref("icon_shade", d.iconLook.shade),
                weight = enumPref("icon_weight", d.iconLook.weight),
                filled = prefs.getBoolean("icon_filled", d.iconLook.filled),
                tint = enumPref("icon_tint", d.iconLook.tint),
            ),
            iconPack = prefs.getString("icon_pack", null),
            iconScale = prefs.getFloat("icon_scale", d.iconScale),
            labelWeight = enumPref("label_weight", d.labelWeight),
            showNotifications = prefs.getBoolean("show_notifications", d.showNotifications),
            haptics = enumPref("haptics", d.haptics),
            clockStyle = enumPref("clock_style", d.clockStyle),
            clockColor = enumPref("clock_color", d.clockColor),
            clockTone = enumPref("clock_tone", d.clockTone),
            showDate = prefs.getBoolean("show_date", d.showDate),
            showBattery = prefs.getBoolean("show_battery", d.showBattery),
            showNextEvent = prefs.getBoolean("show_next_event", d.showNextEvent),
            showMusic = prefs.getBoolean("show_music", d.showMusic),
            leftHanded = prefs.getBoolean("left_handed", d.leftHanded),
            sortByUse = prefs.getBoolean("sort_by_use", d.sortByUse),
            rotate = prefs.getBoolean("rotate", d.rotate),
            autoTheme = prefs.getBoolean("auto_theme", d.autoTheme),
            autoBy = enumPref("auto_by", d.autoBy),
            autoDark = prefs.getBoolean("auto_dark", d.autoDark),
        )
    }

    /** Every setting by its name, for a backup. */
    fun export(): JSONObject {
        update { it } // Writes the ones that were never changed too.
        return JSONObject().apply { prefs.all.forEach { (key, value) -> if (key != CUSTOM_FONT && key != BEFORE_AUTO) put(key, value) } }
    }

    /** Takes the settings of a backup. Values of the wrong type or unknown names are ignored. */
    fun import(json: JSONObject, fontPath: String?) {
        update { it }
        val known = prefs.all
        val editor = prefs.edit()
        known.forEach { (key, current) ->
            val value = json.opt(key)
            when (current) {
                is Boolean -> if (value is Boolean) editor.putBoolean(key, value)
                is Long -> if (value is Number) editor.putLong(key, value.toLong())
                is Float -> if (value is Number && value.toFloat().isFinite()) {
                    editor.putFloat(key, value.toFloat().coerceIn(if (key == "dimming") 0f else 0.5f, if (key == "dimming") 0.8f else 2f))
                }
                is String -> if (value is String) editor.putString(key, value)
            }
        }
        // Copies made before 1.0.27 do not have it: their colours need the wallpaper of the phone.
        if (!json.has("auto_theme")) editor.putBoolean("auto_theme", false)
        editor.remove(BEFORE_AUTO)
        editor.putString("icon_pack", json.opt("icon_pack") as? String)
        editor.putString(CUSTOM_FONT, fontPath)
        if (fontPath == null && json.opt("font") == FontChoice.Custom.name) editor.remove("font")
        editor.apply()
        _settings.value = read()
    }

    fun update(transform: (Settings) -> Settings) {
        val s = transform(_settings.value)
        _settings.value = s
        prefs.edit()
            .putString("font", s.font.name)
            .putString(CUSTOM_FONT, s.customFontPath)
            .putLong("accent_argb", s.accentArgb ?: 0L)
            .putString("text_color", s.textColor.name)
            .putFloat("text_scale", s.textScale)
            .putFloat("dimming", s.dimming)
            .putString("icon_style", s.iconStyle.name)
            .putString("icon_color", s.iconLook.color.name)
            .putString("icon_shade", s.iconLook.shade.name)
            .putString("icon_weight", s.iconLook.weight.name)
            .putBoolean("icon_filled", s.iconLook.filled)
            .putString("icon_tint", s.iconLook.tint.name)
            .putString("icon_pack", s.iconPack)
            .putFloat("icon_scale", s.iconScale)
            .putString("label_weight", s.labelWeight.name)
            .putBoolean("show_notifications", s.showNotifications)
            .putString("haptics", s.haptics.name)
            .putString("clock_style", s.clockStyle.name)
            .putString("clock_color", s.clockColor.name)
            .putString("clock_tone", s.clockTone.name)
            .putBoolean("show_date", s.showDate)
            .putBoolean("show_battery", s.showBattery)
            .putBoolean("show_next_event", s.showNextEvent)
            .putBoolean("show_music", s.showMusic)
            .putBoolean("left_handed", s.leftHanded)
            .putBoolean("sort_by_use", s.sortByUse)
            .putBoolean("rotate", s.rotate)
            .putBoolean("auto_theme", s.autoTheme)
            .putString("auto_by", s.autoBy.name)
            .putBoolean("auto_dark", s.autoDark)
            .apply()
    }

    /** Keeps the look in use, for [restoreLook]. */
    fun rememberLook() {
        update { it }
        val look = JSONObject().apply { LOOK.forEach { put(it, prefs.all[it]) } }
        prefs.edit().putString(BEFORE_AUTO, look.toString()).apply()
    }

    /** Goes back to the look kept by [rememberLook]; the other settings stay. Returns false if there is none. */
    fun restoreLook(): Boolean {
        val look = prefs.getString(BEFORE_AUTO, null)?.let { runCatching { JSONObject(it) }.getOrNull() } ?: return false
        val editor = prefs.edit().remove(BEFORE_AUTO).putBoolean("auto_theme", false)
        LOOK.forEach { key ->
            when (val value = look.opt(key)) {
                is Boolean -> editor.putBoolean(key, value)
                is String -> editor.putString(key, value)
                // JSON does not tell a long from a float.
                is Number -> if (key == "accent_argb") editor.putLong(key, value.toLong()) else editor.putFloat(key, value.toFloat())
            }
        }
        editor.apply()
        _settings.value = read()
        return true
    }

    fun forgetLook() = prefs.edit().remove(BEFORE_AUTO).apply()

    private companion object {
        const val CUSTOM_FONT = "custom_font"
        const val BEFORE_AUTO = "before_auto"
        /** What a theme changes. */
        val LOOK = listOf(
            "font", "accent_argb", "text_color", "dimming", "icon_style", "icon_color", "icon_shade", "icon_weight",
            "icon_filled", "icon_tint", "label_weight", "clock_style", "clock_color", "clock_tone",
        )
    }
}
