package app.senda.launcher.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

data class CalendarEvent(val title: String, val begin: Long, val allDay: Boolean)

object CalendarReader {
    fun hasPermission(context: Context) =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    /**
     * The event to show now: what is on or comes next today, then what lasts all day today, then
     * the first one of the following two days.
     */
    fun nextEvent(context: Context): CalendarEvent? {
        if (!hasPermission(context)) return null
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val day = 24 * 60 * 60 * 1000L
        // All-day events are stored in UTC, so the search starts a day early to find today's anywhere.
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
            .appendPath((now - day).toString())
            .appendPath((now + 2 * day).toString())
            .build()
        val projection = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
        )
        val events = runCatching {
            context.contentResolver.query(
                uri, projection, "${CalendarContract.Instances.VISIBLE} = 1", null,
                "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { c ->
                buildList {
                    while (c.moveToNext()) {
                        val title = c.getString(0).orEmpty()
                        val allDay = c.getInt(3) == 1
                        val begin = if (allDay) localMidnight(c.getLong(1), zone) else c.getLong(1)
                        val end = if (allDay) localMidnight(c.getLong(2), zone) else c.getLong(2)
                        if (end > now && title.isNotBlank()) add(CalendarEvent(title, begin, allDay))
                    }
                }
            }
        }.getOrNull().orEmpty()
        // What began on an earlier day and is still going counts as today's.
        fun dayOf(event: CalendarEvent) = maxOf(Instant.ofEpochMilli(event.begin).atZone(zone).toLocalDate(), today)
        return events.minWithOrNull(compareBy<CalendarEvent>({ dayOf(it) }, { it.allDay }, { it.begin }))
            ?.let { if (it.allDay && it.begin < now) it.copy(begin = today.atStartOfDay(zone).toInstant().toEpochMilli()) else it }
    }

    /** The start, here, of the day that an all-day event gives as midnight UTC. */
    private fun localMidnight(utc: Long, zone: ZoneId): Long =
        Instant.ofEpochMilli(utc).atZone(ZoneOffset.UTC).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()
}
