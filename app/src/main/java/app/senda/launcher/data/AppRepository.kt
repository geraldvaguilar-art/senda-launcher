package app.senda.launcher.data

import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.Collator

/** Keeps the list of launchable apps up to date through [LauncherApps]. */
class AppRepository(private val context: Context) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val iconCache = object : LruCache<String, ImageBitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
    }

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps

    private var refreshJob: Job? = null

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) = changed(packageName)
        override fun onPackageAdded(packageName: String, user: UserHandle) = changed(packageName)
        override fun onPackageChanged(packageName: String, user: UserHandle) = changed(packageName)
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) =
            changed(*packageNames)

        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) =
            changed(*packageNames)
    }

    init {
        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
        refresh()
    }

    private fun changed(vararg packageNames: String) {
        val prefixes = packageNames.toSet()
        iconCache.snapshot().keys.filter { key -> prefixes.any { key.startsWith("$it/") } }
            .forEach { iconCache.remove(it) }
        refresh()
    }

    fun refresh() {
        refreshJob?.cancel()
        refreshJob = scope.launch {
            val collator = Collator.getInstance().apply { strength = Collator.PRIMARY }
            val me = Process.myUserHandle()
            val list = launcherApps.profiles.flatMap { profile ->
                runCatching { launcherApps.getActivityList(null, profile) }.getOrDefault(emptyList())
                    .filter { it.componentName.packageName != context.packageName }
                    .map { info ->
                        AppInfo(
                            label = info.label?.toString()?.trim().orEmpty().ifEmpty { info.componentName.packageName },
                            component = info.componentName,
                            user = profile,
                            isMainProfile = profile == me,
                            activityInfo = info,
                        )
                    }
            }
            _apps.value = list.sortedWith { a, b ->
                val aOther = if (a.letter == '#') 1 else 0
                val bOther = if (b.letter == '#') 1 else 0
                if (aOther != bOther) aOther - bOther else collator.compare(a.label, b.label)
            }
        }
    }

    /** How icons are drawn; part of the cache key so a change reloads every icon. */
    data class IconConfig(val style: IconStyle, val pack: String?, val themedColor: Int, val themedBackground: Int) {
        val id: String = "$style|$pack|$themedColor|$themedBackground"
    }

    @Volatile
    private var iconPack: IconPack? = null

    private fun cacheKey(app: AppInfo, config: IconConfig) = app.key + "@" + config.id

    fun cachedIcon(app: AppInfo, config: IconConfig): ImageBitmap? = iconCache.get(cacheKey(app, config))

    suspend fun loadIcon(app: AppInfo, sizePx: Int, config: IconConfig): ImageBitmap? {
        val key = cacheKey(app, config)
        iconCache.get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val density = context.resources.displayMetrics.densityDpi
                when (config.style) {
                    IconStyle.Themed -> IconRenderer.themed(
                        app.activityInfo.getIcon(density), sizePx, config.themedColor, config.themedBackground,
                    ) ?: app.activityInfo.getBadgedIcon(density).toBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)

                    IconStyle.Pack -> {
                        val pack = config.pack?.let { pkg ->
                            iconPack?.takeIf { it.packageName == pkg } ?: IconPack(context, pkg).also { iconPack = it }
                        }
                        (pack?.iconFor(app.component, density) ?: app.activityInfo.getBadgedIcon(density))
                            .toBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                    }

                    else -> app.activityInfo.getBadgedIcon(density).toBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                }.asImageBitmap()
            }.getOrNull()?.also { iconCache.put(key, it) }
        }
    }

    fun launch(app: AppInfo) {
        launcherApps.startMainActivity(app.component, app.user, null, null)
    }

    fun showAppInfo(app: AppInfo) {
        launcherApps.startAppDetailsActivity(app.component, app.user, null, null)
    }
}
