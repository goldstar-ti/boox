package com.tifunction.xo.muxlauncher.dashboard

import java.time.LocalDateTime
import java.time.format.TextStyle
import java.time.temporal.ChronoField
import java.time.temporal.IsoFields
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * [format] written with Python's strftime codes, filled from [at]. The owner knows these codes
 * from Python, so the Date widget takes them as they are; Java's own patterns (DateTimeFormatter)
 * spell the same things differently. Pure, for the tests.
 *
 * The codes: %a and %A the weekday short and full, %b and %B the month short and full, %d the
 * day, %m the month, %y and %Y the year, %H and %I the hour (24 and 12), %M the minute, %S the
 * second, %p AM or PM, %j the day of the year, %U and %W the week (from Sunday, from Monday),
 * %V the ISO week, %G its year, %u and %w the weekday as a number (1 Monday to 7, 0 Sunday to
 * 6), %e the day padded with a space, %n a new line and %% a percent sign. A dash after the
 * percent sign drops the leading zero, as on Linux: %-d, %-m, %-H. An unknown code is kept as
 * it is written.
 */
fun strftime(format: String, at: LocalDateTime, locale: Locale = Locale.ENGLISH): String {
    val out = StringBuilder()
    var i = 0
    while (i < format.length) {
        val c = format[i]
        if (c != '%' || i + 1 >= format.length) {
            out.append(c)
            i++
            continue
        }
        var j = i + 1
        val unpadded = format[j] == '-'
        if (unpadded) j++
        if (j >= format.length) {
            out.append(format, i, format.length)
            break
        }
        fun num(value: Int, width: Int) = if (unpadded) "$value" else "$value".padStart(width, '0')
        val code = format[j]
        val words: String? = when (code) {
            'a' -> at.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
            'A' -> at.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
            'b', 'h' -> at.month.getDisplayName(TextStyle.SHORT, locale)
            'B' -> at.month.getDisplayName(TextStyle.FULL, locale)
            'd' -> num(at.dayOfMonth, 2)
            'e' -> if (unpadded) "${at.dayOfMonth}" else "${at.dayOfMonth}".padStart(2, ' ')
            'm' -> num(at.monthValue, 2)
            'y' -> num(at.year % 100, 2)
            'Y' -> "${at.year}"
            'H' -> num(at.hour, 2)
            'I' -> num((at.hour + 11) % 12 + 1, 2)
            'M' -> num(at.minute, 2)
            'S' -> num(at.second, 2)
            'p' -> if (at.hour < 12) "AM" else "PM"
            'j' -> num(at.dayOfYear, 3)
            'U' -> num(at.get(WeekFields.of(java.time.DayOfWeek.SUNDAY, 7).weekOfYear()), 2)
            'W' -> num(at.get(WeekFields.of(java.time.DayOfWeek.MONDAY, 7).weekOfYear()), 2)
            'V' -> num(at.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR), 2)
            'G' -> "${at.get(IsoFields.WEEK_BASED_YEAR)}"
            'u' -> "${at.dayOfWeek.value}"
            'w' -> "${at.get(ChronoField.DAY_OF_WEEK) % 7}"
            'n' -> "\n"
            '%' -> "%"
            else -> null
        }
        out.append(words ?: format.substring(i, j + 1))
        i = j + 1
    }
    return out.toString()
}
