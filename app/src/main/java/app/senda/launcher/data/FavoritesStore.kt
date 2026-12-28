package app.senda.launcher.data

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import android.provider.Settings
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

    /** The question about the wallpaper, asked once on a new install. */
    private val _askWallpaper = MutableStateFlow(prefs.getBoolean(ASK_WALLPAPER, false))
    val askWallpaper: StateFlow<Boolean> = _askWallpaper

    /** The "Add apps" row under the first favorites of a new install. */
    private val _showAddApps = MutableStateFlow(prefs.getBoolean(SHOW_ADD_APPS, false))
    val showAddApps: StateFlow<Boolean> = _showAddApps

    fun startFirstRun() {
        _askWallpaper.value = true
        _showAddApps.value = true
        prefs.edit().putBoolean(ASK_WALLPAPER, true).putBoolean(SHOW_ADD_APPS, true).apply()
    }

    fun wallpaperAnswered() {
        _askWallpaper.value = false
        prefs.edit().putBoolean(ASK_WALLPAPER, false).apply()
    }

    fun hideAddApps() {
        if (!_showAddApps.value) return
        _showAddApps.value = false
        prefs.edit().putBoolean(SHOW_ADD_APPS, false).apply()
    }

    private fun read(): List<String> =
        prefs.getString(FAVORITES, null)?.split('\n')?.filter { it.isNotBlank() } ?: emptyList()

    private fun write(list: List<String>) {
        _keys.value = list
        prefs.edit().putString(FAVORITES, list.joinToString("\n")).putBoolean(SEEDED, true).apply()
    }

    /** A change made by the person: from then on they know how to do it. */
    private fun edit(list: List<String>) {
        hideAddApps()
        write(list)
    }

    fun add(key: String) {
        if (key !in _keys.value) edit(_keys.value + key)
    }

    fun remove(key: String) = edit(_keys.value - key)

    fun replaceAll(keys: List<String>) = edit(keys.filter { it.isNotBlank() && '\n' !in it }.distinct())

    fun setOrder(keys: List<String>) = edit(keys.filter { it in _keys.value } + _keys.value.filter { it !in keys })

    fun hideNotificationBanner() {
        _hideNotificationBanner.value = true
        prefs.edit().putBoolean(HIDE_NOTIF_BANNER, true).apply()
    }

    fun hideDefaultBanner() {
        _hideDefaultBanner.value = true
        prefs.edit().putBoolean(HIDE_DEFAULT_BANNER, true).apply()
    }

    /**
     * On the very first run, pins the apps most people use: phone, WhatsApp (or messages when it is not
     * installed), camera, gallery, browser and system settings. Each one is found by what it does.
     */
    fun seedIfNeeded(apps: List<AppInfo>) {
        if (prefs.getBoolean(SEEDED, false) || apps.isEmpty()) return
        val mine = apps.filter { it.isMainProfile }
        fun installed(vararg packages: String) = packages.firstNotNullOfOrNull { pkg -> mine.firstOrNull { it.packageName == pkg } }
        fun main(category: String) = Intent(Intent.ACTION_MAIN).addCategory(category)
        val seeded = listOf(
            find(mine, Intent(Intent.ACTION_DIAL)),
            installed("com.whatsapp", "com.whatsapp.w4b")
                ?: find(mine, Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")), main(Intent.CATEGORY_APP_MESSAGING)),
            find(mine, Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)),
            find(mine, main(Intent.CATEGORY_APP_GALLERY), Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)),
            find(mine, Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")), main(Intent.CATEGORY_APP_BROWSER)),
            find(mine, Intent(Settings.ACTION_SETTINGS)),
        )
        write(seeded.mapNotNull { it?.key }.distinct())
    }

    /**
     * The app the phone uses for the first of [intents] that has one. When the person has not chosen
     * between several, the one that came with the phone.
     */
    private fun find(apps: List<AppInfo>, vararg intents: Intent): AppInfo? {
        val pm = context.packageManager
        // Some packages have several icons, such as phone and contacts: the exact one goes first.
        fun app(activity: ActivityInfo) = apps.firstOrNull { it.component.className == activity.name && it.packageName == activity.packageName }
            ?: apps.firstOrNull { it.packageName == activity.packageName }
        return intents.firstNotNullOfOrNull { intent ->
            runCatching {
                pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.let(::app)
                    ?: pm.queryIntentActivities(intent, 0).mapNotNull { it.activityInfo }
                        .sortedByDescending { it.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM }
                        .firstNotNullOfOrNull(::app)
            }.getOrNull()
        }
    }

    companion object {
        /** True until the first favorites are saved, which happens the first time Senda opens. */
        fun isNewInstall(context: Context) =
            !context.getSharedPreferences("senda", Context.MODE_PRIVATE).getBoolean(SEEDED, false)

        private const val ASK_WALLPAPER = "ask_wallpaper"
        private const val SHOW_ADD_APPS = "show_add_apps"
        private const val FAVORITES = "favorites"
        private const val SEEDED = "favorites_seeded"
        private const val HIDE_NOTIF_BANNER = "hide_notification_banner"
        private const val HIDE_DEFAULT_BANNER = "hide_default_banner"
    }
}
