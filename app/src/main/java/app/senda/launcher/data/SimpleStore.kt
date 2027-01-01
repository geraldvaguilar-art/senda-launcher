package app.senda.launcher.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

/** What is behind the simple home screen. Wallpaper: the phone's own, darkened. Contrast: pure black. */
enum class SimpleBackground { Dark, Light, Wallpaper, Contrast }

/** Drawings: line drawings on each app's colour. Original: the app's own icon. Home: like the normal home screen. */
enum class SimpleIcons { Drawings, Original, Home }

enum class SimpleTextSize(val factor: Float) { Big(1f), Bigger(1.2f), Huge(1.4f) }

/** The simple home screen: big text and a few apps. Kept apart so the normal home screen is never touched. */
data class SimpleMode(
    val enabled: Boolean = false,
    /** Keys of the apps on the home screen, or null while they were never chosen. */
    val apps: List<String>? = null,
    /** No settings button on the screen: they open by holding the clock. */
    val locked: Boolean = true,
    val showAllApps: Boolean = true,
    val background: SimpleBackground = SimpleBackground.Dark,
    /** How much the wallpaper is darkened, so the text can be read on it. */
    val dimming: Float = 0.5f,
    /** Yellow text instead of white on the high contrast background. */
    val yellow: Boolean = false,
    val textSize: SimpleTextSize = SimpleTextSize.Big,
    val icons: SimpleIcons = SimpleIcons.Drawings,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("enabled", enabled)
        .put("locked", locked)
        .put("all_apps", showAllApps)
        .put("background", background.name)
        .put("dimming", dimming.toDouble())
        .put("yellow", yellow)
        .put("text_size", textSize.name)
        .put("icons", icons.name)
        .apply { if (apps != null) put("apps", JSONArray(apps)) }

    companion object {
        const val MAX_APPS = 6
        const val MIN_DIMMING = 0.2f
        const val MAX_DIMMING = 0.85f

        /** Missing values, or values of the wrong type, get the default. */
        fun fromJson(json: JSONObject): SimpleMode {
            val d = SimpleMode()
            fun flag(name: String, default: Boolean) = json.opt(name) as? Boolean ?: default
            return SimpleMode(
                enabled = flag("enabled", d.enabled),
                apps = json.optJSONArray("apps")?.let { list ->
                    (0 until list.length()).mapNotNull { list.opt(it) as? String }.distinct()
                },
                locked = flag("locked", d.locked),
                showAllApps = flag("all_apps", d.showAllApps),
                // Up to 1.0.22 there was only a switch for the light background.
                background = SimpleBackground.entries.find { it.name == json.opt("background") }
                    ?: if (flag("light", false)) SimpleBackground.Light else d.background,
                dimming = (json.opt("dimming") as? Number)?.toFloat()?.takeIf { it.isFinite() }
                    ?.coerceIn(MIN_DIMMING, MAX_DIMMING) ?: d.dimming,
                yellow = flag("yellow", d.yellow),
                textSize = SimpleTextSize.entries.find { it.name == json.opt("text_size") } ?: d.textSize,
                // Up to 1.0.25 they were those of the normal home. Who already uses this mode knows them: no changes.
                icons = SimpleIcons.entries.find { it.name == json.opt("icons") }
                    ?: if (flag("enabled", false)) SimpleIcons.Home else d.icons,
            )
        }
    }
}

class SimpleStore(context: Context) {
    private val prefs = context.getSharedPreferences("senda_simple", Context.MODE_PRIVATE)
    private val _mode = MutableStateFlow(
        prefs.getString(MODE, null)?.let { runCatching { SimpleMode.fromJson(JSONObject(it)) }.getOrNull() } ?: SimpleMode()
    )
    val mode: StateFlow<SimpleMode> = _mode

    /** Whether to suggest the simple mode on the home screen. Only on a new install, until it is answered. */
    private val _offer = MutableStateFlow(readOffer(context))
    val offer: StateFlow<Boolean> = _offer

    private fun readOffer(context: Context): Boolean {
        if (!prefs.contains(OFFER)) {
            prefs.edit().putBoolean(OFFER, FavoritesStore.isNewInstall(context)).apply()
        }
        return prefs.getBoolean(OFFER, false)
    }

    fun update(transform: (SimpleMode) -> SimpleMode) {
        val new = transform(_mode.value)
        _mode.value = new
        prefs.edit().putString(MODE, new.toJson().toString()).apply()
        if (new.enabled) hideOffer()
    }

    fun hideOffer() {
        _offer.value = false
        prefs.edit().putBoolean(OFFER, false).apply()
    }

    private companion object {
        const val MODE = "mode"
        const val OFFER = "offer"
    }
}
