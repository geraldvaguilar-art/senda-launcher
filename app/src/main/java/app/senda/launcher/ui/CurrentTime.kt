package app.senda.launcher.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleStartEffect

/**
 * The current time in milliseconds, updated every minute while the screen is visible.
 *
 * It listens to the system instead of waiting with a timer: timers stop while the phone is in deep
 * sleep, so after a long rest the clock would keep showing an old time for up to a minute.
 */
@Composable
fun rememberCurrentTime(): State<Long> {
    val context = LocalContext.current
    val time = remember { mutableLongStateOf(System.currentTimeMillis()) }
    LifecycleStartEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                time.longValue = System.currentTimeMillis()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        time.longValue = System.currentTimeMillis()
        onStopOrDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    return time
}
