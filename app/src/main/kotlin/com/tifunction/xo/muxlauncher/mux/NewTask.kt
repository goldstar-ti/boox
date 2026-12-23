package com.tifunction.xo.muxlauncher.mux

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** When a new task is due, as the choices on the New task screen name it. */
val dueChoices = listOf("none", "today", "tomorrow", "next_week")

/** The day [choice] means, counted from [today]. Next week is the coming Monday. Null for none. */
fun dueDate(choice: String, today: LocalDate): LocalDate? = when (choice) {
    "today" -> today
    "tomorrow" -> today.plusDays(1)
    "next_week" -> today.with(TemporalAdjusters.next(DayOfWeek.MONDAY))
    else -> null
}

/**
 * What is sent to Mux to make a task: the fixed fields from mux.local.yaml ([body], such as
 * the kind of item), then the title, the due date and, when [pick] is on, today as the day it
 * is picked for. Dates are written 2026-12-21, as Mux writes them.
 */
fun newTaskFields(title: String, due: LocalDate?, pick: Boolean, today: LocalDate, body: Map<String, String>): Map<String, String> =
    buildMap {
        putAll(body)
        put("title", title.trim())
        if (due != null) put("due_on", due.toString())
        if (pick) put("planned_on", today.toString())
    }

/**
 * How adding a task or an Inbox line ended. [Refused] carries what Mux said, for the screen;
 * the others say the request never reached Mux, or Mux wants a sign-in.
 */
sealed interface AddResult {
    data object Added : AddResult
    data class Refused(val detail: String) : AddResult

    /** An Inbox line kept on the tablet, to be sent when Mux can be reached. */
    data object Queued : AddResult
    data object Offline : AddResult
    data object SignedOut : AddResult
}

/** The words of Mux's error answer, {"detail": "..."}, or "" when the answer has none. */
fun muxDetail(answer: String): String =
    Regex("\"detail\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"").find(answer)?.groupValues?.get(1)?.replace("\\\"", "\"").orEmpty()
