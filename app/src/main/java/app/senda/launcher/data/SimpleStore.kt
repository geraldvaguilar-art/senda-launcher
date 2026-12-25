package app.senda.launcher.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

/** The simple home screen: big text and a few apps. Kept apart so the normal home screen is never touched. */
data class SimpleMode(
    val enabled: Boolean = false,
    /** Keys of the apps on the home screen, or null while they were never chosen. */
    val apps: List<String>? = null,
    /** No settings button on the screen: they open by holding the clock. */
    val locked: Boolean = true,
    val showAllApps: Boolean = true,
    val light: Boolean = false,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("enabled", enabled)
        .put("locked", locked)
        .put("all_apps", showAllApps)
        .put("light", light)
        .apply { if (apps != null) put("apps", JSONArray(apps)) }

    companion object {
        const val MAX_APPS = 6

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
                light = flag("light", d.light),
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
