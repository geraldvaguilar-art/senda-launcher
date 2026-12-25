package app.senda.launcher.widgets

import android.app.Activity
import android.app.ActivityOptions
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.widget.Toast
import androidx.core.content.edit
import app.senda.launcher.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

/** A widget of another app on the home screen. [height] is in dp; the width is always the whole row. */
data class HomeWidget(val id: Int, val height: Int)

/** Adds, keeps and removes the widgets of other apps. Their ids only mean something on this phone. */
class WidgetHost(private val context: Context) {
    private val manager = AppWidgetManager.getInstance(context)
    private val prefs = context.getSharedPreferences("senda_widgets", Context.MODE_PRIVATE)
    private val host = object : AppWidgetHost(context, HOST_ID) {
        override fun onProvidersChanged() = dropMissing()
    }

    private val _widgets = MutableStateFlow(read())
    val widgets: StateFlow<List<HomeWidget>> = _widgets

    /** Grows every time a widget is added, so that the screen can go and show it. */
    private val _added = MutableStateFlow(0)
    val added: StateFlow<Int> = _added

    /** The widget waiting for a permission or for its settings, or 0. Saved in case Android closes Senda meanwhile. */
    private var pending: Int
        get() = prefs.getInt("pending", 0)
        set(value) = prefs.edit { putInt("pending", value) }

    init {
        dropMissing()
        // Left behind when adding a widget was interrupted.
        val used = _widgets.value.map { it.id } + pending
        boundIds()?.filter { it !in used }?.forEach(host::deleteAppWidgetId)
    }

    private fun boundIds(): List<Int>? = runCatching { host.appWidgetIds.toList() }.getOrNull()

    /** Forgets the widgets whose app was uninstalled, or that came from the backup of another phone. */
    private fun dropMissing() {
        val bound = boundIds() ?: return
        if (_widgets.value.any { it.id !in bound }) write(_widgets.value.filter { it.id in bound })
    }

    private fun read(): List<HomeWidget> = prefs.getString("widgets", null).orEmpty().split(';').mapNotNull { item ->
        val (id, height) = item.split(':').mapNotNull(String::toIntOrNull).takeIf { it.size == 2 } ?: return@mapNotNull null
        HomeWidget(id, height.coerceIn(MIN_HEIGHT, MAX_HEIGHT))
    }

    private fun write(list: List<HomeWidget>) {
        _widgets.value = list
        prefs.edit { putString("widgets", list.joinToString(";") { "${it.id}:${it.height}" }) }
    }

    fun start() {
        dropMissing()
        runCatching { host.startListening() }
    }

    fun stop() {
        runCatching { host.stopListening() }
    }

    fun providers(): List<AppWidgetProviderInfo> = manager.installedProviders.let { own ->
        // Work profile widgets are asked for separately.
        val profiles = runCatching { manager.installedProvidersOfOtherProfiles(context) }.getOrDefault(emptyList())
        own + profiles
    }.filter { it.widgetCategory and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN != 0 }

    /** A live preview for widgets that bring no picture: the one the app made (Android 15) or its sample layout (Android 12). */
    fun previewView(activity: Context, info: AppWidgetProviderInfo): AppWidgetHostView? = runCatching {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        val made = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            runCatching {
                manager.getWidgetPreview(info.provider, info.profile, AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN)
            }.getOrNull()
        } else null
        if (made == null && info.previewLayout == 0) return null
        val sample = info.clone()
        if (info.previewLayout != 0) sample.initialLayout = info.previewLayout
        AppWidgetHostView(activity).apply {
            setAppWidget(-1, sample)
            updateAppWidget(made)
        }
    }.getOrNull()

    fun info(id: Int): AppWidgetProviderInfo? = runCatching { manager.getAppWidgetInfo(id) }.getOrNull()

    fun createView(activity: Context, id: Int): AppWidgetHostView? {
        val info = info(id) ?: return null
        return runCatching { host.createView(activity, id, info) }.getOrNull()
    }

    /** Tells the widget how much room it has, so that it can pick the right layout. */
    fun resize(view: AppWidgetHostView, width: Float, height: Float) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                view.updateAppWidgetSize(Bundle(), listOf(SizeF(width, height)))
            } else {
                @Suppress("DEPRECATION")
                view.updateAppWidgetSize(null, width.roundToInt(), height.roundToInt(), width.roundToInt(), height.roundToInt())
            }
        }
    }

    // --- Adding: permission, then the widget's own settings if it has them, then the home screen ---

    fun add(activity: Activity, info: AppWidgetProviderInfo) {
        cancelPending()
        val id = runCatching { host.allocateAppWidgetId() }.getOrNull() ?: return failed()
        pending = id
        val allowed = runCatching { manager.bindAppWidgetIdIfAllowed(id, info.profile, info.provider, null) }.getOrDefault(false)
        if (allowed) return configure(activity, id)
        val ask = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)
        @Suppress("DEPRECATION")
        runCatching { activity.startActivityForResult(ask, REQUEST_BIND) }.onFailure { failed() }
    }

    private fun configure(activity: Activity, id: Int) {
        val info = info(id) ?: return failed()
        if (info.configure == null || info.canSkipSettings()) return finish(id)
        if (!openSettings(activity, id, REQUEST_CONFIGURE)) failed()
    }

    private fun openSettings(activity: Activity, id: Int, request: Int): Boolean = runCatching {
        val options = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                .toBundle()
        } else null
        host.startAppWidgetConfigureActivityForResult(activity, id, 0, request, options)
    }.isSuccess

    fun onActivityResult(activity: Activity, request: Int, result: Int) {
        val id = pending
        if (id == 0 || request != REQUEST_BIND && request != REQUEST_CONFIGURE) return
        when {
            result != Activity.RESULT_OK -> cancelPending()
            request == REQUEST_BIND -> configure(activity, id)
            else -> finish(id)
        }
    }

    private fun finish(id: Int) {
        pending = 0
        val density = context.resources.displayMetrics.density
        val height = ((info(id)?.minHeight ?: 0) / density).roundToInt().coerceIn(DEFAULT_MIN_HEIGHT, DEFAULT_MAX_HEIGHT)
        write(_widgets.value + HomeWidget(id, height))
        _added.value++
    }

    private fun cancelPending() {
        if (pending != 0) host.deleteAppWidgetId(pending)
        pending = 0
    }

    private fun failed() {
        cancelPending()
        Toast.makeText(context, R.string.widget_failed, Toast.LENGTH_LONG).show()
    }

    // --- Changing the ones on the home screen ---

    fun canReconfigure(info: AppWidgetProviderInfo): Boolean = info.configure != null &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
        info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE != 0

    fun reconfigure(activity: Activity, id: Int) {
        openSettings(activity, id, REQUEST_RECONFIGURE)
    }

    fun setHeight(id: Int, height: Int) =
        write(_widgets.value.map { if (it.id == id) it.copy(height = height.coerceIn(MIN_HEIGHT, MAX_HEIGHT)) else it })

    fun move(id: Int, delta: Int) {
        val list = _widgets.value.toMutableList()
        val from = list.indexOfFirst { it.id == id }
        if (from < 0) return
        val item = list.removeAt(from)
        list.add((from + delta).coerceIn(0, list.size), item)
        write(list)
    }

    fun remove(id: Int) {
        write(_widgets.value.filter { it.id != id })
        host.deleteAppWidgetId(id)
    }

    companion object {
        private const val HOST_ID = 1024
        private const val REQUEST_BIND = 101
        private const val REQUEST_CONFIGURE = 102
        private const val REQUEST_RECONFIGURE = 103
        const val MIN_HEIGHT = 48
        const val MAX_HEIGHT = 480
        private const val DEFAULT_MIN_HEIGHT = 80
        private const val DEFAULT_MAX_HEIGHT = 320
    }
}

private fun AppWidgetProviderInfo.canSkipSettings(): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
    val both = AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL or
        AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE
    return widgetFeatures and both == both
}

private fun AppWidgetManager.installedProvidersOfOtherProfiles(context: Context): List<AppWidgetProviderInfo> {
    val me = android.os.Process.myUserHandle()
    return context.getSystemService(android.content.pm.LauncherApps::class.java).profiles
        .filter { it != me }
        .flatMap { getInstalledProvidersForProfile(it) }
}
