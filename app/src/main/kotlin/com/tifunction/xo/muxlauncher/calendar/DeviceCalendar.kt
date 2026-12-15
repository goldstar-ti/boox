package com.tifunction.xo.muxlauncher.calendar

import android.Manifest
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** One occurrence of a calendar event. A repeating event gives one of these per time it happens. */
data class Event(
    val title: String,
    val start: LocalDateTime,
    val end: LocalDateTime,
    val allDay: Boolean,
)

/**
 * The tablet's own calendar: the standard Android calendar provider, which the Google account
 * keeps in step with the owner's calendars. It is a local copy, so it works with no network.
 */
object DeviceCalendar {

    fun allowed(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    /**
     * Every event that touches the days [from] to [to], both included, in time order with
     * all-day events first on each day. Instances, not Events, is read because Instances has
     * each repeat of a repeating event worked out already.
     */
    fun between(resolver: ContentResolver, from: LocalDate, to: LocalDate, zone: ZoneId): List<Event> {
        val begin = from.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = to.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().let {
            ContentUris.appendId(it, begin)
            ContentUris.appendId(it, end)
            it.build()
        }
        val columns = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.VISIBLE,
        )
        val events = ArrayList<Event>()
        resolver.query(uri, columns, null, null, "${CalendarContract.Instances.BEGIN} ASC")?.use { cursor ->
            while (cursor.moveToNext()) {
                // A calendar the owner has hidden in the calendar app stays hidden here.
                if (cursor.getInt(4) == 0) continue
                val allDay = cursor.getInt(3) == 1
                // All-day events are stored at midnight UTC, so they are read in UTC.
                val eventZone = if (allDay) ZoneId.of("UTC") else zone
                events += Event(
                    title = cursor.getString(0).orEmpty(),
                    start = LocalDateTime.ofInstant(Instant.ofEpochMilli(cursor.getLong(1)), eventZone),
                    end = LocalDateTime.ofInstant(Instant.ofEpochMilli(cursor.getLong(2)), eventZone),
                    allDay = allDay,
                )
            }
        }
        return events.sortedWith(compareBy({ it.start.toLocalDate() }, { !it.allDay }, { it.start }))
    }
}

/** The events on [day]: those that start on it, or that run over it. */
fun eventsOn(events: List<Event>, day: LocalDate): List<Event> =
    events.filter { event ->
        val lastDay = if (event.allDay || event.end.toLocalTime() == java.time.LocalTime.MIDNIGHT) {
            event.end.toLocalDate().minusDays(1)
        } else {
            event.end.toLocalDate()
        }
        !day.isBefore(event.start.toLocalDate()) && !day.isAfter(maxOf(lastDay, event.start.toLocalDate()))
    }
