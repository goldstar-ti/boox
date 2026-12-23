package com.tifunction.xo.muxlauncher.mux

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// What Mux's check-ins send: the day's check-in cards for the routine widget, and the habits
// of the last few weeks for the habits widget. The field names were read from Mux's own code
// (its check-ins widgets module), not guessed. Only the fields the launcher shows are read.

/** How far a check-in that counts towards a goal has come: [done] of [count] in its [period]. */
@Serializable
data class CheckinProgress(
    val done: Int = 0,
    val count: Int = 0,
    val period: String = "",
)

/**
 * One check-in of the day: morning, evening, the weekly review. [state] is Mux's word for
 * where it stands ("done" once finished). [dueAt] and [doneAt] are times of day, "21:30", or
 * empty. [url] is the page where the owner sits the check-in, a path on Mux's own address;
 * empty for one that has not started today.
 */
@Serializable
data class CheckinCard(
    val type: String = "",
    val label: String = "",
    val icon: String = "",
    val slot: String = "",
    val id: Long? = null,
    val state: String = "",
    val started: Boolean = false,
    @SerialName("due_at") val dueAt: String = "",
    @SerialName("done_at") val doneAt: String = "",
    val url: String = "",
    val progress: CheckinProgress? = null,
) {
    val done: Boolean get() = state == "done"
}

/** The day's check-ins: those on today's routine ([cards]) and the others that are due ([others]). */
@Serializable
data class MuxCheckins(
    val day: String = "",
    val cards: List<CheckinCard> = emptyList(),
    val others: List<CheckinCard> = emptyList(),
) {
    /** Every check-in, today's routine first. */
    val all: List<CheckinCard> get() = cards + others
}

fun parseMuxCheckins(json: String): MuxCheckins = muxJson.decodeFromString(MuxCheckins.serializer(), json)

/** A kind of check-in, in Mux's heatmap of check-ins. */
@Serializable
data class HeatType(val code: String = "", val label: String = "")

/** One day of one kind of check-in: [state] is done, part, none or future. */
@Serializable
data class HeatCell(
    val day: String = "",
    val type: String = "",
    val state: String = "",
    val count: Int = 0,
)

/** One chip of a set of chips, a habit the owner marks on the days it was kept. */
@Serializable
data class HeatChip(
    val id: Long = 0,
    val label: String = "",
    val active: Boolean = true,
)

/** A chip marked on a day. */
@Serializable
data class ChipMark(val day: String = "", val chip: Long = 0)

/**
 * The habits route's answer, in either of the two shapes Mux sends: the heatmap of check-ins
 * ([types] and [cells]) or one set of chips ([chips] and [marks]). The habits widget reads
 * whichever the route in mux.local.yaml gives.
 */
@Serializable
data class MuxHabits(
    val from: String = "",
    val to: String = "",
    val types: List<HeatType> = emptyList(),
    val cells: List<HeatCell> = emptyList(),
    val chips: List<HeatChip> = emptyList(),
    val marks: List<ChipMark> = emptyList(),
)

fun parseMuxHabits(json: String): MuxHabits = muxJson.decodeFromString(MuxHabits.serializer(), json)

/** How one habit stands on one day. */
enum class HabitMark { Done, Part, Open, Future }

/** A week of habits as the widget draws it: the habits' names, the seven days, and a mark for each habit on each day. */
data class HabitWeek(
    val habits: List<String>,
    val days: List<LocalDate>,
    // marks[habit][day], in the order of habits and days.
    val marks: List<List<HabitMark>>,
)

/**
 * The week holding [today], from [weekStart], out of [habits]. A day after today is Future
 * whatever Mux says, since the heatmap ends today. A day Mux sent nothing for is Open.
 */
fun habitWeek(habits: MuxHabits, today: LocalDate, weekStart: DayOfWeek): HabitWeek {
    val first = today.with(TemporalAdjusters.previousOrSame(weekStart))
    val days = List(7) { first.plusDays(it.toLong()) }
    fun mark(day: LocalDate, done: Boolean, part: Boolean = false) = when {
        day.isAfter(today) -> HabitMark.Future
        done -> HabitMark.Done
        part -> HabitMark.Part
        else -> HabitMark.Open
    }
    return if (habits.types.isNotEmpty()) {
        val byKey = habits.cells.associateBy { it.type to it.day }
        HabitWeek(
            habits = habits.types.map { it.label },
            days = days,
            marks = habits.types.map { type ->
                days.map { day ->
                    val state = byKey[type.code to day.toString()]?.state
                    mark(day, done = state == "done", part = state == "part")
                }
            },
        )
    } else {
        val chips = habits.chips.filter { it.active }
        val marked = habits.marks.map { it.chip to it.day }.toSet()
        HabitWeek(
            habits = chips.map { it.label },
            days = days,
            marks = chips.map { chip -> days.map { day -> mark(day, done = (chip.id to day.toString()) in marked) } },
        )
    }
}

/** Whole days an item has waited by [today], from its waiting_since, or null when it has no such date. */
fun waitingDays(item: MuxItem, today: LocalDate): Long? {
    val since = item.waitingSince?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() } ?: return null
    return java.time.temporal.ChronoUnit.DAYS.between(since, today).coerceAtLeast(0)
}

/** The day of the week config.yaml dashboard.week_start names. */
fun weekStartDay(name: String): DayOfWeek = if (name == "sunday") DayOfWeek.SUNDAY else DayOfWeek.MONDAY
