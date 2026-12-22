package com.tifunction.xo.muxlauncher.mux

import com.tifunction.xo.muxlauncher.settings.SettingsParser
import com.tifunction.xo.muxlauncher.ui.dashboard.importantDate
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// The samples below are written to the shapes read from Mux's code, with generic content.
class MuxCheckinsTest {

    @Test
    fun theDaysCheckinsParse() {
        val json = """
            {"day": "2026-12-22",
             "cards": [
               {"type": "morning", "label": "Morning", "icon": "sun", "slot": "am", "id": 4, "state": "done",
                "started": true, "due_at": "", "done_at": "09:02", "url": "/page/4", "progress": null, "extra": 1},
               {"type": "evening", "label": "Evening", "icon": "moon", "slot": "pm", "id": null, "state": "open",
                "started": false, "due_at": "21:30", "done_at": "", "url": "", "progress": null}
             ],
             "others": [
               {"type": "weekly", "label": "Weekly review", "icon": "list", "slot": "", "state": "open",
                "progress": {"done": 1, "count": 3, "period": "week"}}
             ]}
        """.trimIndent()
        val checkins = parseMuxCheckins(json)
        assertEquals(listOf("Morning", "Evening", "Weekly review"), checkins.all.map { it.label })
        assertTrue(checkins.cards[0].done)
        assertEquals("09:02", checkins.cards[0].doneAt)
        assertFalse(checkins.cards[1].done)
        assertEquals("21:30", checkins.cards[1].dueAt)
        assertNull(checkins.cards[1].id)
        assertEquals(3, checkins.others[0].progress?.count)
    }

    private val monday = LocalDate.of(2026, 12, 21)
    private val wednesday = monday.plusDays(2)

    @Test
    fun aHeatmapGivesAWeekOfMarks() {
        val json = """
            {"from": "2026-12-01", "to": "2026-12-23",
             "types": [{"code": "am", "label": "Morning"}, {"code": "pm", "label": "Evening"}],
             "cells": [
               {"day": "2026-12-21", "type": "am", "state": "done", "count": 1},
               {"day": "2026-12-22", "type": "am", "state": "part", "count": 1},
               {"day": "2026-12-21", "type": "pm", "state": "none", "count": 0},
               {"day": "2026-12-24", "type": "pm", "state": "done", "count": 1}
             ]}
        """.trimIndent()
        val week = habitWeek(parseMuxHabits(json), wednesday, DayOfWeek.MONDAY)
        assertEquals(listOf("Morning", "Evening"), week.habits)
        assertEquals(monday, week.days.first())
        assertEquals(7, week.days.size)
        assertEquals(listOf(HabitMark.Done, HabitMark.Part, HabitMark.Open, HabitMark.Future), week.marks[0].take(4))
        // A day after today is Future whatever Mux says.
        assertEquals(HabitMark.Future, week.marks[1][3])
        assertEquals(HabitMark.Open, week.marks[1][0])
    }

    @Test
    fun aSetOfChipsGivesAWeekOfMarks() {
        val json = """
            {"set": "habits", "label": "Habits", "from": "2026-12-01", "to": "2026-12-23",
             "chips": [{"id": 1, "label": "Walk", "tone": "", "flag": false, "active": true},
                       {"id": 2, "label": "Old", "active": false},
                       {"id": 3, "label": "Read", "active": true}],
             "marks": [{"day": "2026-12-20", "chip": 1}, {"day": "2026-12-22", "chip": 3}]}
        """.trimIndent()
        val habits = parseMuxHabits(json)
        // The week starts on Sunday: the 20th is its first day.
        val week = habitWeek(habits, wednesday, DayOfWeek.SUNDAY)
        assertEquals(listOf("Walk", "Read"), week.habits)
        assertEquals(LocalDate.of(2026, 12, 20), week.days.first())
        assertEquals(HabitMark.Done, week.marks[0][0])
        assertEquals(HabitMark.Open, week.marks[0][1])
        assertEquals(HabitMark.Done, week.marks[1][2])
        assertEquals(HabitMark.Future, week.marks[1][4])
    }

    @Test
    fun weekStartReadsSundayAndElseMonday() {
        assertEquals(DayOfWeek.SUNDAY, weekStartDay("sunday"))
        assertEquals(DayOfWeek.MONDAY, weekStartDay("monday"))
    }

    @Test
    fun aWaitingItemCountsItsDays() {
        val json = """
            {"data": [
              {"id": 1, "title": "Quote", "waiting_on": "Supplier", "waiting_since": "2026-12-15", "due_time": "08:00:00"},
              {"id": 2, "title": "Reply"}
            ]}
        """.trimIndent()
        val items = parseMuxPage(json)
        assertEquals("Supplier", items[0].waitingOn)
        assertEquals("08:00:00", items[0].dueTime)
        assertEquals(7L, waitingDays(items[0], LocalDate.of(2026, 12, 22)))
        assertNull(waitingDays(items[1], LocalDate.of(2026, 12, 22)))
        // A date in the future counts as none, not a negative age.
        assertEquals(0L, waitingDays(items[0], LocalDate.of(2026, 12, 1)))
    }

    @Test
    fun anImportantDateShowsItsDayAndTime() {
        fun read(name: String) = File("../design/launcher/yaml", name).readText()
        val text = SettingsParser.parse(read("text.yaml"), read("config.yaml"), read("type.yaml"), read("taxonomy.yaml")).text
        val withTime = importantDate(text, MuxItem(id = 1, dueOn = "2026-12-21", dueTime = "08:00:00"))
        val dayOnly = importantDate(text, MuxItem(id = 2, dueOn = "2026-12-21"))
        assertTrue(withTime, withTime.contains("21") && withTime.contains("Dec") && withTime.contains("08:00"))
        assertTrue(dayOnly, dayOnly.contains("Mon") && !dayOnly.contains(":"))
        assertEquals(text.get("board_widgets", "no_date"), importantDate(text, MuxItem(id = 3)))
    }

    @Test
    fun checkinRoutesAreOptional() {
        val base = """
            url: "https://example.org/app"
            sign_in: { path: "/in", user_field: "u", password_field: "p", cookie: "c" }
            lists: { tasks: "/tasks" }
        """.trimIndent()
        assertEquals("", parseMuxLocal(base).checkins.today)
        val withRoutes = parseMuxLocal(base + "\ncheckins: { today: \"/a\", habits: \"/b\", page: \"/c\" }")
        assertEquals("/a", withRoutes.checkins.today)
        assertEquals("/b", withRoutes.checkins.habits)
        assertEquals("/c", withRoutes.checkins.page)
    }
}
