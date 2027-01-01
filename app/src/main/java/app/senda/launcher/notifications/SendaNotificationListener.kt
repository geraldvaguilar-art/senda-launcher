package app.senda.launcher.notifications

import android.app.ActivityOptions
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import app.senda.launcher.data.AppInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The newest notification of an app, shown under it in the lists. */
data class AppNotification(
    val appKey: String,
    val title: String,
    val text: String,
    val count: Int,
    val postTime: Long,
    val contentIntent: PendingIntent?,
    val keys: List<String>,
    val autoCancelKey: String?,
)

/** Shared state between the listener service and the UI. */
object NotificationStore {
    private val _byApp = MutableStateFlow<Map<String, AppNotification>>(emptyMap())
    val byApp: StateFlow<Map<String, AppNotification>> = _byApp

    internal var service: SendaNotificationListener? = null

    internal fun publish(map: Map<String, AppNotification>) {
        _byApp.value = map
    }

    /** Opens what the notification points to. Returns false when it cannot. */
    fun open(context: Context, notification: AppNotification): Boolean {
        if (notification.contentIntent?.openFrom(context) != true) return false
        notification.autoCancelKey?.let { key -> runCatching { service?.cancelNotification(key) } }
        return true
    }

    fun dismiss(notification: AppNotification) {
        val service = service ?: return
        runCatching { service.cancelNotifications(notification.keys.toTypedArray()) }
    }
}

/**
 * Opens the screen of another app. From Android 14 the system silently ignores it unless Senda, which
 * is the app on the screen, allows it. Returns false when it cannot be opened.
 */
internal fun PendingIntent.openFrom(context: Context): Boolean = try {
    val options = ActivityOptions.makeBasic()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        @Suppress("DEPRECATION")
        options.setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
    }
    send(context, 0, null, null, null, null, options.toBundle())
    true
} catch (_: PendingIntent.CanceledException) {
    false
}

/**
 * Whether this is the controls of a player and not a message. Players only mark theirs as ongoing
 * while they play, so a paused video would otherwise look like any other notification.
 */
internal fun Notification.isMediaPlayer(): Boolean =
    category == Notification.CATEGORY_TRANSPORT ||
        extras.containsKey(Notification.EXTRA_MEDIA_SESSION) ||
        extras.getString(Notification.EXTRA_TEMPLATE).orEmpty() in MEDIA_TEMPLATES

private val MEDIA_TEMPLATES = setOf(
    Notification.MediaStyle::class.java.name,
    Notification.DecoratedMediaCustomViewStyle::class.java.name,
)

class SendaNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        NotificationStore.service = this
        rebuild()
    }

    override fun onListenerDisconnected() {
        if (NotificationStore.service === this) NotificationStore.service = null
        NotificationStore.publish(emptyMap())
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) = rebuild()

    override fun onNotificationRemoved(sbn: StatusBarNotification?) = rebuild()

    override fun onDestroy() {
        if (NotificationStore.service === this) NotificationStore.service = null
        super.onDestroy()
    }

    private fun rebuild() {
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        val result = active
            .filter { !it.isOngoing && it.packageName != packageName && !it.notification.isMediaPlayer() }
            .groupBy { AppInfo.notificationKey(it.packageName, it.user) }
            .mapNotNull { (appKey, list) ->
                val isSummary = { sbn: StatusBarNotification ->
                    sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0
                }
                val messages = list.filterNot(isSummary).ifEmpty { list }
                val latest = messages.maxByOrNull { it.postTime } ?: return@mapNotNull null
                val extras = latest.notification.extras
                val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                val text = (extras.getCharSequence(Notification.EXTRA_TEXT)
                    ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT))?.toString()?.trim().orEmpty()
                if (title.isEmpty() && text.isEmpty()) return@mapNotNull null
                val autoCancel = latest.notification.flags and Notification.FLAG_AUTO_CANCEL != 0
                appKey to AppNotification(
                    appKey = appKey,
                    title = title,
                    text = text,
                    count = messages.size,
                    postTime = latest.postTime,
                    contentIntent = latest.notification.contentIntent,
                    keys = list.map { it.key },
                    autoCancelKey = if (autoCancel) latest.key else null,
                )
            }
            .toMap()
        NotificationStore.publish(result)
    }
}
