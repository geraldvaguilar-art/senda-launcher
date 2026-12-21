package app.senda.launcher.ui

import android.app.Application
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
import app.senda.launcher.data.FavoritesStore
import app.senda.launcher.data.Settings
import app.senda.launcher.data.SettingsStore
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

    val settings: StateFlow<Settings> = settingsStore.settings
    fun updateSettings(transform: (Settings) -> Settings) = settingsStore.update(transform)

    val apps: StateFlow<List<AppInfo>> = repository.apps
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

    fun refreshSystemState() {
        _hasNotificationAccess.value =
            NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        _isDefaultLauncher.value = context.packageManager
            .resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName == context.packageName
    }

    fun onHomePressed() {
        _homePresses.value++
    }

    fun cachedIcon(app: AppInfo): ImageBitmap? = repository.cachedIcon(app)
    suspend fun loadIcon(app: AppInfo, sizePx: Int): ImageBitmap? = repository.loadIcon(app, sizePx)

    fun launch(app: AppInfo) {
        runCatching { repository.launch(app) }.onFailure {
            Toast.makeText(context, R.string.launch_failed, Toast.LENGTH_SHORT).show()
            repository.refresh()
        }
    }

    fun openNotification(app: AppInfo, notification: AppNotification) {
        if (!NotificationStore.open(context, notification)) launch(app)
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
    fun toggleFavorite(app: AppInfo) = if (isFavorite(app)) removeFavorite(app) else addFavorite(app)
    fun hideNotificationBanner() = favoritesStore.hideNotificationBanner()
    fun hideDefaultBanner() = favoritesStore.hideDefaultBanner()
}
