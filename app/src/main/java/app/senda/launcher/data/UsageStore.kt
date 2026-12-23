package app.senda.launcher.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.pow

/**
 * Remembers how often each app is opened from Senda, only on the phone. Every launch adds one
 * point and points lose half their value every two weeks, so the order follows current habits.
 */
class UsageStore(context: Context) {
    private val prefs = context.getSharedPreferences("senda_usage", Context.MODE_PRIVATE)

    private val _scores = MutableStateFlow(read())
    val scores: StateFlow<Map<String, Float>> = _scores

    private fun read(): Map<String, Float> {
        val now = System.currentTimeMillis()
        return prefs.all.mapNotNull { (key, value) ->
            val parts = (value as? String)?.split('|') ?: return@mapNotNull null
            val score = parts.getOrNull(0)?.toFloatOrNull() ?: return@mapNotNull null
            val time = parts.getOrNull(1)?.toLongOrNull() ?: return@mapNotNull null
            key to score * decay(now - time)
        }.toMap()
    }

    fun recordLaunch(key: String) {
        val scores = read()
        val score = (scores[key] ?: 0f) + 1f
        prefs.edit().putString(key, "$score|${System.currentTimeMillis()}").apply()
        _scores.value = scores + (key to score)
    }

    private fun decay(elapsed: Long) = 0.5.pow(elapsed.coerceAtLeast(0) / HALF_LIFE).toFloat()

    private companion object {
        const val HALF_LIFE = 14.0 * 24 * 60 * 60 * 1000
    }
}
