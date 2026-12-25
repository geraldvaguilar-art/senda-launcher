package app.senda.launcher.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Ordered list of pinned apps (by [AppInfo.key]) plus a few small preferences. */
class FavoritesStore(private val context: Context) {
    private val prefs = context.getSharedPreferences("senda", Context.MODE_PRIVATE)

    private val _keys = MutableStateFlow(read())
    val keys: StateFlow<List<String>> = _keys

    private val _hideNotificationBanner = MutableStateFlow(prefs.getBoolean(HIDE_NOTIF_BANNER, false))
    val hideNotificationBanner: StateFlow<Boolean> = _hideNotificationBanner

    private val _hideDefaultBanner = MutableStateFlow(prefs.getBoolean(HIDE_DEFAULT_BANNER, false))
    val hideDefaultBanner: StateFlow<Boolean> = _hideDefaultBanner

    private fun read(): List<String> =
        prefs.getString(FAVORITES, null)?.split('\n')?.filter { it.isNotBlank() } ?: emptyList()

    private fun write(list: List<String>) {
        _keys.value = list
        prefs.edit().putString(FAVORITES, list.joinToString("\n")).putBoolean(SEEDED, true).apply()
    }

    fun add(key: String) {
        if (key !in _keys.value) write(_keys.value + key)
    }

    fun remove(key: String) = write(_keys.value - key)

    fun replaceAll(keys: List<String>) = write(keys.filter { it.isNotBlank() && '\n' !in it }.distinct())

    fun setOrder(keys: List<String>) = write(keys.filter { it in _keys.value } + _keys.value.filter { it !in keys })

    fun hideNotificationBanner() {
        _hideNotificationBanner.value = true
        prefs.edit().putBoolean(HIDE_NOTIF_BANNER, true).apply()
    }

    fun hideDefaultBanner() {
        _hideDefaultBanner.value = true
        prefs.edit().putBoolean(HIDE_DEFAULT_BANNER, true).apply()
    }

    /** On the very first run, pins the default phone, messages, camera and browser apps. */
    fun seedIfNeeded(apps: List<AppInfo>) {
        if (prefs.getBoolean(SEEDED, false) || apps.isEmpty()) return
        val pm = context.packageManager
        val intents = listOf(
            Intent(Intent.ACTION_DIAL),
            Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")),
        )
        val packages = intents.mapNotNull { intent ->
            runCatching {
                pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
            }.getOrNull()?.takeIf { it != "android" }
        }.distinct()
        val seeded = packages.mapNotNull { pkg -> apps.firstOrNull { it.isMainProfile && it.packageName == pkg }?.key }
        write(seeded)
    }

    companion object {
        /** True until the first favorites are saved, which happens the first time Senda opens. */
        fun isNewInstall(context: Context) =
            !context.getSharedPreferences("senda", Context.MODE_PRIVATE).getBoolean(SEEDED, false)

        private const val FAVORITES = "favorites"
        private const val SEEDED = "favorites_seeded"
        private const val HIDE_NOTIF_BANNER = "hide_notification_banner"
        private const val HIDE_DEFAULT_BANNER = "hide_default_banner"
    }
}
