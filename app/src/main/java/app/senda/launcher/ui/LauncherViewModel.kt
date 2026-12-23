package app.senda.launcher.ui

import android.app.Application
import android.app.WallpaperManager
import android.graphics.Typeface
import android.os.Build
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.compose.ui.graphics.ImageBitmap
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.senda.launcher.R
import app.senda.launcher.data.AppInfo
import app.senda.launcher.data.AppRepository
import app.senda.launcher.data.CalendarEvent
import app.senda.launcher.data.CalendarReader
import app.senda.launcher.data.FavoritesStore
import app.senda.launcher.data.FontChoice
import app.senda.launcher.data.IconPack
import app.senda.launcher.data.IconPackInfo
import app.senda.launcher.notifications.MediaInfo
import app.senda.launcher.notifications.MediaWatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import app.senda.launcher.data.Settings
import app.senda.launcher.data.SettingsStore
import app.senda.launcher.data.UsageStore
import app.senda.launcher.notifications.AppNotification
import app.senda.launcher.notifications.NotificationStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val context get() = getApplication<Application>()
    private val repository = AppRepository(application)
    private val favoritesStore = FavoritesStore(application)
    private val settingsStore = SettingsStore(application)
    private val usageStore = UsageStore(application)
    private val mediaWatcher = MediaWatcher(application)
    private val _nextEvent = MutableStateFlow<CalendarEvent?>(null)

    val settings: StateFlow<Settings> = settingsStore.settings
    fun updateSettings(transform: (Settings) -> Settings) = settingsStore.update(transform)

    val apps: StateFlow<List<AppInfo>> = repository.apps
    val usage: StateFlow<Map<String, Float>> = usageStore.scores
    val favoriteKeys: StateFlow<List<String>> = favoritesStore.keys
    val notifications: StateFlow<Map<String, AppNotification>> = NotificationStore.byApp
    val hideNotificationBanner: StateFlow<Boolean> = favoritesStore.hideNotificationBanner
    val hideDefaultBanner: StateFlow<Boolean> = favoritesStore.hideDefaultBanner

    val favorites: StateFlow<List<AppInfo>> = combine(apps, favoriteKeys) { apps, keys ->
        val byKey = apps.associateBy { it.key }
        keys.mapNotNull { byKey[it] }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _hasNotificationAccess = MutableStateFlow(false)
    val hasNotificationAccess: StateFlow<Boolean> = _hasNotificationAccess

    private val _isDefaultLauncher = MutableStateFlow(true)
    val isDefaultLauncher: StateFlow<Boolean> = _isDefaultLauncher

    /** Increases every time the Home button is pressed while Senda is open. */
    private val _homePresses = MutableStateFlow(0)
    val homePresses: StateFlow<Int> = _homePresses

    init {
        viewModelScope.launch {
            favoritesStore.seedIfNeeded(apps.first { it.isNotEmpty() })
        }
        refreshSystemState()
    }

    override fun onCleared() {
        mediaWatcher.stop()
    }

    fun refreshSystemState() {
        _hasNotificationAccess.value =
            NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
        if (_hasNotificationAccess.value) mediaWatcher.start() else mediaWatcher.stop()
        refreshCalendar()
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        _isDefaultLauncher.value = context.packageManager
            .resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName == context.packageName
    }

    fun onHomePressed() {
        _homePresses.value++
    }

    fun cachedIcon(app: AppInfo, config: AppRepository.IconConfig): ImageBitmap? = repository.cachedIcon(app, config)
    suspend fun loadIcon(app: AppInfo, sizePx: Int, config: AppRepository.IconConfig): ImageBitmap? =
        repository.loadIcon(app, sizePx, config)

    // --- Home widgets -------------------------------------------------------------------------

    val media: StateFlow<MediaInfo?> = mediaWatcher.media
    fun mediaPlayPause() = mediaWatcher.playPause()
    fun mediaNext() = mediaWatcher.next()
    fun mediaPrevious() = mediaWatcher.previous()
    fun mediaOpen() = mediaWatcher.open()

    val nextEvent: StateFlow<CalendarEvent?> = _nextEvent

    fun refreshCalendar() {
        if (!settings.value.showNextEvent) {
            _nextEvent.value = null
            return
        }
        viewModelScope.launch(Dispatchers.IO) { _nextEvent.value = CalendarReader.nextEvent(context) }
    }

    fun openCalendar() {
        runCatching {
            context.startActivity(
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    // --- Customisation ------------------------------------------------------------------------

    fun iconPacks(): List<IconPackInfo> = IconPack.installed(context)

    /** An app to preview icon styles with: the first favorite, or any app. */
    fun sampleApp(): AppInfo? = favorites.value.firstOrNull() ?: apps.value.firstOrNull()

    /** Colours taken from the current wallpaper (Android 8.1+). */
    fun wallpaperColors(): List<Long> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return emptyList()
        return runCatching {
            val colors = WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            listOfNotNull(colors?.primaryColor, colors?.secondaryColor, colors?.tertiaryColor)
                .map { it.toArgb().toLong() and 0xFFFFFFFFL }
        }.getOrDefault(emptyList())
    }

    /** Copies a font picked by the user into the app and selects it. Returns false if it is not a font. */
    suspend fun importFont(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "fonts").apply { mkdirs() }
        val file = File(dir, "custom_${System.currentTimeMillis()}.ttf")
        val copied = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input -> file.outputStream().use { input.copyTo(it) } }
        }.getOrNull() != null
        val valid = copied && runCatching { Typeface.Builder(file).build() != null }.getOrDefault(false)
        if (!valid) {
            file.delete()
            return@withContext false
        }
        dir.listFiles()?.filter { it != file }?.forEach { it.delete() }
        updateSettings { it.copy(font = FontChoice.Custom, customFontPath = file.absolutePath) }
        true
    }

    fun launch(app: AppInfo) {
        runCatching {
            repository.launch(app)
            usageStore.recordLaunch(app.key)
        }.onFailure {
            Toast.makeText(context, R.string.launch_failed, Toast.LENGTH_SHORT).show()
            repository.refresh()
        }
    }

    fun openNotification(app: AppInfo, notification: AppNotification) {
        if (NotificationStore.open(context, notification)) usageStore.recordLaunch(app.key) else launch(app)
    }

    fun dismissNotification(notification: AppNotification) = NotificationStore.dismiss(notification)

    fun showAppInfo(app: AppInfo) {
        runCatching { repository.showAppInfo(app) }
    }

    fun uninstall(app: AppInfo) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_DELETE, Uri.fromParts("package", app.packageName, null))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun isFavorite(app: AppInfo) = app.key in favoriteKeys.value
    fun addFavorite(app: AppInfo) = favoritesStore.add(app.key)
    fun removeFavorite(app: AppInfo) = favoritesStore.remove(app.key)
    fun moveFavorite(app: AppInfo, delta: Int) = favoritesStore.move(app.key, delta)
    fun setFavoriteOrder(keys: List<String>) = favoritesStore.setOrder(keys)
    fun toggleFavorite(app: AppInfo) = if (isFavorite(app)) removeFavorite(app) else addFavorite(app)
    fun hideNotificationBanner() = favoritesStore.hideNotificationBanner()
    fun hideDefaultBanner() = favoritesStore.hideDefaultBanner()
}
