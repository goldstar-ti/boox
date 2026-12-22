package com.tifunction.xo.muxlauncher.dashboard

// The control wheel of the D boards: the rail drawn as a round cluster of buttons. What each
// button runs is a key in config.yaml (launcher.dashboard.wheel), read here into a WheelSlot.
// Pure, so the tests can check every kind of key without a screen.

/** What one button of the wheel runs. */
sealed interface WheelSlot {
    /** No button in this place: the wheel keeps the gap, as the boards do. */
    data object Empty : WheelSlot

    /** A screen the rail switches to, by its key: home, today, tasks, diary or boards. */
    data class Screen(val key: String) : WheelSlot

    /** The rail's paging: -1 turns back, 1 turns on, 0 shows the count. */
    data class Page(val delta: Int) : WheelSlot

    /** What the rail's New button opens (config.yaml rail.new_button). */
    data object New : WheelSlot

    /** Shows the header and the rail over a full-screen dashboard. */
    data object Chrome : WheelSlot

    /** A rail menu, which opens beside the button. */
    data class Menu(val key: String) : WheelSlot

    /** A shortcut, which runs at once. */
    data class Shortcut(val key: String) : WheelSlot
}

/** The screens a wheel button can switch to. Each is a RailScreen by its name in lower case. */
val wheelScreens = listOf("home", "today", "tasks", "diary", "boards")

/**
 * The slot [key] names, or null when it names nothing the launcher has. The words of the
 * wheel itself come first, then the screens, then the rail's menus, then the shortcuts, so a
 * menu and a shortcut never stand in for "next" or "home".
 */
fun wheelSlot(key: String, menus: Set<String>, shortcuts: Set<String>): WheelSlot? = when (key) {
    "" -> WheelSlot.Empty
    "back" -> WheelSlot.Page(-1)
    "page" -> WheelSlot.Page(0)
    "next" -> WheelSlot.Page(1)
    "new" -> WheelSlot.New
    "chrome" -> WheelSlot.Chrome
    in wheelScreens -> WheelSlot.Screen(key)
    in menus -> WheelSlot.Menu(key)
    in shortcuts -> WheelSlot.Shortcut(key)
    else -> null
}

/**
 * The angle of each of [count] places round the ring, in degrees clockwise from the
 * right-hand side, starting at [startAngle]. Every place takes an equal share of the circle,
 * so an empty slot leaves a gap the size of a button.
 */
fun ringAngles(count: Int, startAngle: Double): List<Double> =
    List(count) { i -> (startAngle + i * 360.0 / count) % 360.0 }

/** True when [placements] hold a control wheel, which then stands in for the corner arrow of a full-screen dashboard. */
fun hasWheel(placements: List<Placement>): Boolean = placements.any { it.widget == "wheel" }
