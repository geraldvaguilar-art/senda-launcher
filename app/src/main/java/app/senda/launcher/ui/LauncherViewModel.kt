package app.senda.launcher.ui

import android.app.Application
import android.app.WallpaperManager
import android.graphics.Typeface
import android.os.Build
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.res.Configuration
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.compose.ui.graphics.ImageBitmap
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.senda.launcher.R
import app.senda.launcher.data.AppEdit
import app.senda.launcher.data.AppEditsStore
import app.senda.launcher.data.AppIcons
import app.senda.launcher.data.AppInfo
import app.senda.launcher.data.AppRepository
import app.senda.launcher.data.AppShortcut
import app.senda.launcher.data.AutoBy
import app.senda.launcher.data.Backup
import app.senda.launcher.data.CalendarEvent
import app.senda.launcher.data.CalendarReader
import app.senda.launcher.data.FavoritesStore
import app.senda.launcher.data.FontChoice
import app.senda.launcher.data.IconImages
import app.senda.launcher.data.IconPack
import app.senda.launcher.data.IconPackInfo
import app.senda.launcher.notifications.MediaInfo
import app.senda.launcher.notifications.MediaWatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalTime
import app.senda.launcher.data.Settings
import app.senda.launcher.data.SettingsStore
import app.senda.launcher.data.SimpleMode
import app.senda.launcher.data.SimpleStore
import app.senda.launcher.data.UsageStore
import app.senda.launcher.notifications.AppNotification
import app.senda.launcher.notifications.NotificationStore
import app.senda.launcher.widgets.WidgetHost
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Hours of the light theme when it goes by the hour. */
private const val DAY_STARTS = 6
private const val DAY_ENDS = 18

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val context get() = getApplication<Application>()
    private val editsStore = AppEditsStore(application)
    private val repository = AppRepository(application, editsStore::imageFile)
    private val favoritesStore = FavoritesStore(application)
    private val settingsStore = SettingsStore(application)
    // Before the first favorites are saved: it needs to know if this is a new install.
    private val simpleStore = SimpleStore(application)
    /** Widgets of other apps. */
    val widgets = WidgetHost(application)
    private val usageStore = UsageStore(application)
    private val backup = Backup(application, settingsStore, favoritesStore, editsStore, simpleStore)
    private val mediaWatcher = MediaWatcher(application)
    private val _nextEvent = MutableStateFlow<CalendarEvent?>(null)

    val settings: StateFlow<Settings> = settingsStore.settings
    fun updateSettings(transform: (Settings) -> Settings) = settingsStore.update(transform)

    /** Choosing a theme by hand turns the automatic one off. */
    fun applyTheme(preset: ThemePreset) {
        settingsStore.forgetLook()
        settingsStore.update { preset.applyTo(it).copy(autoTheme = false) }
    }

    /** Turning it off brings back the look there was before. */
    fun setAutoTheme(on: Boolean) {
        if (on == settings.value.autoTheme) return
        if (on) {
            settingsStore.rememberLook()
            val dark = isNight()
            settingsStore.update { autoPreset(dark).applyTo(it).copy(autoTheme = true, autoDark = dark) }
        } else if (!settingsStore.restoreLook()) {
            // Nothing kept, as after restoring a backup. Light text can be read on most wallpapers.
            applyTheme(SendaPreset)
        }
    }

    /** Changes between the light and the night theme when it is time. */
    fun followDayAndNight() {
        val dark = isNight()
        if (settings.value.autoTheme && settings.value.autoDark != dark) {
            settingsStore.update {
                val untouched = autoPreset(!dark).applyTo(it) == it
                (if (untouched) autoPreset(dark).applyTo(it) else autoPreset(dark).applyColors(it)).copy(autoDark = dark)
            }
        }
    }

    fun setAutoBy(by: AutoBy) {
        settingsStore.update { it.copy(autoBy = by) }
        followDayAndNight()
    }

    private fun isNight(): Boolean = when (settings.value.autoBy) {
        AutoBy.Hour -> LocalTime.now().hour !in DAY_STARTS until DAY_ENDS
        AutoBy.Phone ->
            context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    }

    /** Every app, with the names and icons chosen by the user; [apps] leaves out the hidden ones. */
    val allApps: StateFlow<List<AppInfo>> = combine(repository.apps, editsStore.edits) { apps, edits ->
        AppInfo.sorted(apps.map { it.edited(edits[it.key]) })
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private fun hiddenIn(edits: Map<String, AppEdit>) = edits.filterValues { it.hidden }.keys.toSet()
    val hiddenKeys: StateFlow<Set<String>> = editsStore.edits.map(::hiddenIn)
        .stateIn(viewModelScope, SharingStarted.Eagerly, hiddenIn(editsStore.edits.value))

    val apps: StateFlow<List<AppInfo>> = combine(allApps, hiddenKeys) { apps, hidden ->
        apps.filter { it.key !in hidden }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val usage: StateFlow<Map<String, Float>> = usageStore.scores
    val favoriteKeys: StateFlow<List<String>> = favoritesStore.keys
    val notifications: StateFlow<Map<String, AppNotification>> = NotificationStore.byApp
    val hideNotificationBanner: StateFlow<Boolean> = favoritesStore.hideNotificationBanner
    val hideDefaultBanner: StateFlow<Boolean> = favoritesStore.hideDefaultBanner

    val favorites: StateFlow<List<AppInfo>> = combine(apps, favoriteKeys) { apps, keys ->
        val byKey = apps.associateBy { it.key }
        keys.mapNotNull { byKey[it] }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // --- Simple mode --------------------------------------------------------------------------

    val simple: StateFlow<SimpleMode> = simpleStore.mode
    val offerSimple: StateFlow<Boolean> = simpleStore.offer

    /** The apps of the simple home screen: the chosen ones or, before choosing, the first favorites. */
    val simpleApps: StateFlow<List<AppInfo>> = combine(apps, favorites, simple) { apps, favorites, mode ->
        val byKey = apps.associateBy { it.key }
        mode.apps?.mapNotNull { byKey[it] }?.take(SimpleMode.MAX_APPS) ?: favorites.take(4)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun updateSimple(transform: (SimpleMode) -> SimpleMode) = simpleStore.update(transform)
    fun setSimpleApps(apps: List<AppInfo>) = simpleStore.update { mode -> mode.copy(apps = apps.map { it.key }) }

    /** Turning it on keeps the apps on screen, so later changes to the favorites do not move them. */
    fun setSimpleEnabled(enabled: Boolean) {
        val shown = simpleApps.value.map { it.key }
        simpleStore.update { it.copy(enabled = enabled, apps = it.apps ?: shown.ifEmpty { null }) }
    }

    fun hideSimpleOffer() = simpleStore.hideOffer()

    private val _hasNotificationAccess = MutableStateFlow(false)
    val hasNotificationAccess: StateFlow<Boolean> = _hasNotificationAccess

    private val _isDefaultLauncher = MutableStateFlow(true)
    val isDefaultLauncher: StateFlow<Boolean> = _isDefaultLauncher

    /** Increases every time the Home button is pressed while Senda is open. */
    private val _homePresses = MutableStateFlow(0)
    val homePresses: StateFlow<Int> = _homePresses

    val askWallpaper: StateFlow<Boolean> = favoritesStore.askWallpaper
    fun wallpaperAnswered() = favoritesStore.wallpaperAnswered()
    val showAddApps: StateFlow<Boolean> = favoritesStore.showAddApps
    fun hideAddApps() = favoritesStore.hideAddApps()

    init {
        // Only new installs start with the Senda theme: whoever updates keeps their home as it was,
        // also if they never changed a setting. So the defaults of Settings must stay as they are.
        if (FavoritesStore.isNewInstall(application) && settingsStore.untouched) {
            settingsStore.update { SendaPreset.applyTo(it) }
            favoritesStore.startFirstRun()
        }
        viewModelScope.launch {
            favoritesStore.seedIfNeeded(repository.apps.first { it.isNotEmpty() })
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
        repository.refreshIfLanguageChanged()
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

    /** Opens the app that is playing: the player's own screen or, if it has none, the app itself. */
    fun mediaOpen() {
        val packageName = media.value?.packageName ?: return
        if (mediaWatcher.open()) return
        repository.apps.value.firstOrNull { it.packageName == packageName }?.let(::launch)
    }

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

    /** A few apps to preview icons with, favorites first. */
    fun sampleApps(count: Int): List<AppInfo> = (favorites.value + apps.value).distinctBy { it.key }.take(count)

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

    /** What an app offers to do directly, such as a new tab. Never makes the person wait. */
    suspend fun shortcuts(app: AppInfo): List<AppShortcut> {
        val reading = viewModelScope.async(Dispatchers.IO) { repository.shortcuts(app) }
        return withTimeoutOrNull(300) { reading.await() }.orEmpty()
    }

    fun openShortcut(app: AppInfo, shortcut: ShortcutInfo) {
        runCatching {
            repository.openShortcut(shortcut)
            usageStore.recordLaunch(app.key)
        }.onFailure { Toast.makeText(context, R.string.launch_failed, Toast.LENGTH_SHORT).show() }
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

    // --- Changes to an app --------------------------------------------------------------------

    private val _editing = MutableStateFlow<AppInfo?>(null)
    /** The app whose name and icon are being edited. */
    val editing: StateFlow<AppInfo?> = _editing

    fun startEditing(app: AppInfo) { _editing.value = app }
    fun stopEditing() { _editing.value = null }

    fun saveEdit(app: AppInfo, name: String, icon: String?) {
        val newName = name.trim().take(AppEditsStore.MAX_NAME).takeIf { it.isNotEmpty() && it != app.originalLabel }
        editsStore.update(app.key) { it.copy(name = newName, icon = icon) }
    }

    fun setHidden(app: AppInfo, hidden: Boolean) = editsStore.update(app.key) { it.copy(hidden = hidden) }

    /** Copies a picture into the app and returns its icon id, or null if it cannot be read. */
    suspend fun importIcon(uri: Uri): String? = withContext(Dispatchers.IO) {
        val file = editsStore.newImageFile()
        if (IconImages.save(context, uri, file)) AppIcons.image(file.name) else null.also { file.delete() }
    }

    // --- Backup -------------------------------------------------------------------------------

    suspend fun saveBackup(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = backup.create().toByteArray()
            context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(bytes) }
        }.isSuccess
    }

    suspend fun restoreBackup(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = context.contentResolver.openInputStream(uri)!!.use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    out.write(buffer, 0, read)
                    if (out.size() > Backup.MAX_BYTES) return@runCatching false
                }
                out.toByteArray()
            }
            backup.restore(bytes.decodeToString()).also { followDayAndNight() }
        }.getOrDefault(false)
    }

    fun isFavorite(app: AppInfo) = app.key in favoriteKeys.value
    fun addFavorite(app: AppInfo) = favoritesStore.add(app.key)
    fun removeFavorite(app: AppInfo) = favoritesStore.remove(app.key)
    fun moveFavorite(app: AppInfo, delta: Int) {
        // Only the ones on screen count: hidden or removed apps can still have a place in the saved list.
        val keys = favorites.value.mapTo(mutableListOf()) { it.key }
        val from = keys.indexOf(app.key)
        if (from < 0) return
        keys.removeAt(from)
        keys.add((from + delta).coerceIn(0, keys.size), app.key)
        favoritesStore.setOrder(keys)
    }
    fun setFavoriteOrder(keys: List<String>) = favoritesStore.setOrder(keys)
    fun toggleFavorite(app: AppInfo) = if (isFavorite(app)) removeFavorite(app) else addFavorite(app)
    fun hideNotificationBanner() = favoritesStore.hideNotificationBanner()
    fun hideDefaultBanner() = favoritesStore.hideDefaultBanner()
}
