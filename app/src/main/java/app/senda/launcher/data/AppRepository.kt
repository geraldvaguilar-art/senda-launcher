package app.senda.launcher.data

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.LocaleList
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
import java.io.File

/** More than these would push the rest of the menu off the screen. */
private const val MAX_SHORTCUTS = 4
private const val SHORTCUT_ICON = 96

class AppShortcut(val info: ShortcutInfo, val label: String, val icon: ImageBitmap?)

/** Keeps the list of launchable apps up to date through [LauncherApps]. */
class AppRepository(private val context: Context, private val imageFile: (String) -> File) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val iconCache = object : LruCache<String, ImageBitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
    }

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps

    private var refreshJob: Job? = null

    /** Languages the names were last read in. */
    private var locales = LocaleList.getDefault()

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

    /** Reads the names again when the language changed, which for one app alone sends no other notice. */
    fun refreshIfLanguageChanged() {
        val now = LocaleList.getDefault()
        if (now == locales) return
        locales = now
        refresh()
    }

    fun refresh() {
        refreshJob?.cancel()
        refreshJob = scope.launch {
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
            _apps.value = list
        }
    }

    /** How icons are drawn; part of the cache key so a change reloads every icon. */
    data class IconConfig(val style: IconStyle, val look: IconLook, val pack: String?, val colors: IconRenderer.Colors) {
        val id: String = "$style|$look|$pack|$colors"
    }

    @Volatile
    private var iconPack: IconPack? = null

    private fun cacheKey(app: AppInfo, config: IconConfig) = "${app.key}@${app.label}@${app.icon}@${config.id}"

    fun cachedIcon(app: AppInfo, config: IconConfig): ImageBitmap? = iconCache.get(cacheKey(app, config))

    suspend fun loadIcon(app: AppInfo, sizePx: Int, config: IconConfig): ImageBitmap? {
        val key = cacheKey(app, config)
        iconCache.get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val density = context.resources.displayMetrics.densityDpi
                val image = AppIcons.imageOf(app.icon)?.let { BitmapFactory.decodeFile(imageFile(it).path) }
                val drawing = AppIcons.drawingOf(app.icon)
                val bitmap: Bitmap = if (image != null) {
                    Bitmap.createScaledBitmap(image, sizePx, sizePx, true)
                } else if (app.icon == AppIcons.ORIGINAL) {
                    badgedIcon(app, density).toBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                } else if (drawing != null) {
                    // Styles that show the app's own icon have no look for drawings, so they use the line one.
                    val style = when (config.style) {
                        IconStyle.Default, IconStyle.None, IconStyle.Pack, IconStyle.Grayscale -> IconStyle.Line
                        else -> config.style
                    }
                    IconRenderer.render(
                        plainIcon(app, density), sizePx, style, config.look, config.colors,
                        IconRenderer.Drawings(drawing, null, app.label.take(1).uppercase(), app.packageName, forced = true),
                    )
                } else when (config.style) {
                    IconStyle.Default, IconStyle.None ->
                        badgedIcon(app, density).toBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)

                    IconStyle.Pack -> {
                        val pack = config.pack?.let { pkg ->
                            iconPack?.takeIf { it.packageName == pkg } ?: IconPack(context, pkg).also { iconPack = it }
                        }
                        (pack?.iconFor(app.component, density) ?: badgedIcon(app, density))
                            .toBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                    }

                    else -> IconRenderer.render(
                        plainIcon(app, density), sizePx, config.style, config.look, config.colors,
                        IconRenderer.Drawings(
                            known = LineIconMap.known(app.packageName, app.originalLabel),
                            generic = LineIconMap.generic(app.activityInfo.applicationInfo.category),
                            letter = app.label.take(1).uppercase(),
                            app = app.packageName,
                        ),
                    )
                }
                bitmap.asImageBitmap()
            }.getOrNull()?.also { iconCache.put(key, it) }
        }
    }

    /** What Android draws for apps whose icon it could not load. */
    private val placeholder: Bitmap by lazy { context.packageManager.defaultActivityIcon.toBitmap(48, 48, Bitmap.Config.ARGB_8888) }

    private fun isPlaceholder(icon: Drawable) = icon.toBitmap(48, 48, Bitmap.Config.ARGB_8888).sameAs(placeholder)

    /**
     * The app's icon. Asking for a given density fails for some apps and Android answers with a
     * generic robot, so in that case the icon is loaded again through the package manager.
     */
    private fun plainIcon(app: AppInfo, density: Int): Drawable {
        val icon = app.activityInfo.getIcon(density)
        if (!isPlaceholder(icon)) return icon
        val pm = context.packageManager
        val others = sequenceOf<() -> Drawable>(
            { app.activityInfo.getIcon(0) },
            { pm.getActivityIcon(app.component) },
            { pm.getApplicationIcon(app.packageName) },
        )
        return others.mapNotNull { runCatching(it).getOrNull() }.firstOrNull { !isPlaceholder(it) } ?: icon
    }

    private fun badgedIcon(app: AppInfo, density: Int): Drawable =
        context.packageManager.getUserBadgedIcon(plainIcon(app, density), app.user)

    fun launch(app: AppInfo) {
        launcherApps.startMainActivity(app.component, app.user, null, null)
    }

    /**
     * The shortcuts an app publishes, its fixed ones first. Android only gives them to the default home
     * app; for any other it throws, and the menu stays without them.
     */
    fun shortcuts(app: AppInfo): List<AppShortcut> = runCatching {
        val query = LauncherApps.ShortcutQuery()
            .setPackage(app.packageName)
            .setActivity(app.component)
            .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC)
        val density = context.resources.displayMetrics.densityDpi
        launcherApps.getShortcuts(query, app.user).orEmpty()
            .filter { it.isEnabled && !it.shortLabel.isNullOrBlank() }
            .sortedWith(compareBy({ !it.isDeclaredInManifest }, { it.rank }))
            .take(MAX_SHORTCUTS)
            .map { info ->
                val icon = runCatching { launcherApps.getShortcutIconDrawable(info, density)?.let(::shortcutIcon) }
                AppShortcut(info, info.shortLabel.toString().trim(), icon.getOrNull())
            }
    }.getOrDefault(emptyList())

    /** Drawn at its own size first: some have margins in fixed units, which leave a tiny drawing when it is made smaller. */
    private fun shortcutIcon(icon: Drawable): ImageBitmap {
        val width = icon.intrinsicWidth.coerceIn(SHORTCUT_ICON, 512)
        val height = icon.intrinsicHeight.coerceIn(SHORTCUT_ICON, 512)
        return Bitmap.createScaledBitmap(icon.toBitmap(width, height), SHORTCUT_ICON, SHORTCUT_ICON, true).asImageBitmap()
    }

    fun openShortcut(shortcut: ShortcutInfo) = launcherApps.startShortcut(shortcut, null, null)

    fun showAppInfo(app: AppInfo) {
        launcherApps.startAppDetailsActivity(app.component, app.user, null, null)
    }
}
