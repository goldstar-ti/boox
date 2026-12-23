package com.tifunction.xo.muxlauncher.settings

import com.tifunction.xo.muxlauncher.dashboard.WheelSlot
import com.tifunction.xo.muxlauncher.dashboard.wheelSlot
import com.tifunction.xo.muxlauncher.eink.refreshModes
import com.tifunction.xo.muxlauncher.ui.icons.ChromeIcons

/** The kinds of shortcut, and the fields each one must have filled in. */
val shortcutKinds: Map<String, (Shortcut) -> List<String>> = mapOf(
    "app" to { s -> listOf(s.`package`) },
    "link" to { s -> listOf(s.`package`, s.link) },
    "app_shortcut" to { s -> listOf(s.`package`, s.id) },
    "settings" to { s -> listOf(s.action) },
    "broadcast" to { s -> listOf(s.`package`, s.receiver, s.action) },
    "switch" to { s -> listOf(s.setting, s.`package`, s.receiver, s.onAction, s.offAction) },
    "global_setting" to { s -> listOf(s.setting) },
    "light" to { s -> listOf(s.preset) },
    "refresh" to { s -> listOf(s.mode) },
    "screen" to { s -> listOf(s.screen) },
    "calendar_event" to { _ -> emptyList() },
    "app_category" to { s -> listOf(s.category) },
)

/** Where the rail's first button may start (config.yaml rail.start). */
val railStarts = listOf("strips", "title")

/**
 * The launcher screens a "screen" shortcut can open: all apps, the pinned apps, a new task
 * in μx, a line for μx's Inbox, the New notebook screen (as a pen notebook), a Quick
 * notebook made at once, the Today, Tasks and Diary screens, editing the dashboard on screen (Home from any other
 * screen), the header's search field (shown over a full-screen dashboard, ready to type in), the
 * logo editor, and the rail over a full-screen dashboard: pinned beside it, shown over it, or hidden.
 */
val shortcutScreens = listOf("apps", "pinned", "new_task", "capture", "new_notebook", "quick_notebook", "today", "tasks", "diary", "edit_dashboard", "search", "edit_logo", "rail_pin", "rail_show", "rail_hide")

/**
 * Checks the shortcuts and the rail's menus as the files load, the same way an unknown key
 * is caught: a shortcut of a kind the app does not have, a menu row that names no shortcut,
 * a missing word or a missing icon stops the app at once with the key in the message, not
 * when the owner first taps that button.
 */
fun checkRail(settings: Settings) {
    val shortcuts = settings.launcher.shortcuts
    val rail = settings.launcher.rail
    val text = settings.text
    val presets = settings.launcher.eink.frontLight.presets

    for ((key, shortcut) in shortcuts) {
        val at = "launcher.shortcuts.$key"
        val needs = requireNotNull(shortcutKinds[shortcut.open]) { "$at: open is \"${shortcut.open}\", which is not one of ${shortcutKinds.keys}" }
        require(needs(shortcut).none { it.isEmpty() }) { "$at: a ${shortcut.open} shortcut is missing one of its fields" }
        when (shortcut.open) {
            "light" -> require(shortcut.preset in presets.keys + listOf("custom", "off")) { "$at: \"${shortcut.preset}\" is not a preset under eink.front_light.presets, nor custom nor off" }
            "refresh" -> require(shortcut.mode in refreshModes) { "$at: \"${shortcut.mode}\" is not one of $refreshModes" }
            "screen" -> require(shortcut.screen in shortcutScreens) { "$at: \"${shortcut.screen}\" is not one of $shortcutScreens" }
            "global_setting" -> require(shortcut.fallback.isEmpty() || shortcut.fallback in shortcuts) { "$at: fallback \"${shortcut.fallback}\" is not a shortcut" }
        }
        // A refresh shortcut is named by its mode under refresh_modes; every other one by its key.
        if (shortcut.open != "refresh") require(key in text.keys("shortcuts")) { "text.yaml shortcuts has no words for $key" }
    }
    for ((name, preset) in presets) {
        require(preset.brightness in 0..100 && preset.warmth in 0..100) { "eink.front_light.presets.$name: brightness and warmth go from 0 to 100" }
    }
    for ((key, menu) in rail.menus) {
        require(key !in shortcuts) { "launcher.rail.menus.$key has the same key as a shortcut" }
        require(key in text.keys("rail_menus")) { "text.yaml rail_menus has no words for $key" }
        require(key in text.keys("rail_menu_titles")) { "text.yaml rail_menu_titles has no title for $key" }
        require(menu.icon in ChromeIcons.tabler) { "launcher.rail.menus.$key: no icon called ${menu.icon}" }
        require(menu.items.isNotEmpty()) { "launcher.rail.menus.$key has no items" }
        for (item in menu.items) require(item in shortcuts) { "launcher.rail.menus.$key: \"$item\" is not a shortcut" }
    }
    for (key in rail.top) {
        if (key in rail.menus) continue
        require(key in shortcuts) { "launcher.rail.top: \"$key\" is neither a menu nor a shortcut" }
        val icon = requireNotNull(rail.icons[key]) { "launcher.rail.icons has no icon for $key, which stands on the rail" }
        require(icon in ChromeIcons.tabler) { "launcher.rail.icons.$key: no icon called $icon" }
        require("${key}_short" in text.keys("shortcuts")) { "text.yaml shortcuts has no ${key}_short, the short name for the rail" }
    }
    // The New button at the foot of the rail: a menu, a shortcut, or "" for the New notebook screen.
    require(rail.newButton.isEmpty() || rail.newButton in rail.menus || rail.newButton in shortcuts) {
        "launcher.rail.new_button: \"${rail.newButton}\" is neither a menu nor a shortcut"
    }
    require(rail.start in railStarts) { "launcher.rail.start is \"${rail.start}\", which is not one of $railStarts" }
    require(rail.menuWidth > 0 && rail.menuRow > 0 && rail.menuTitle > 0) { "launcher.rail: menu_width, menu_row and menu_title must be more than 0" }
    checkBoardWidgets(settings)
}

/** How the launcher can open a μx module (config.yaml mux_modules). */
val moduleKinds = listOf("native", "web")

/**
 * Checks the μx modules as the files load, on the settings as written, before the μx menu's
 * rows are filled in: a native module must name a shortcut, since that is its row; a web one
 * must not, since the shortcut would never be used; and the menu must not list rows of its own.
 */
fun checkMuxModules(launcher: LauncherConfig) {
    for ((key, module) in launcher.muxModules) {
        val at = "launcher.mux_modules.$key"
        require(module.open in moduleKinds) { "$at: open is \"${module.open}\", which is not one of $moduleKinds" }
        if (module.open == "native") {
            require(module.shortcut in launcher.shortcuts) { "$at: \"${module.shortcut}\" is not a shortcut" }
        } else {
            require(module.shortcut.isEmpty()) { "$at: a web module has no shortcut" }
        }
    }
    val rows = launcher.muxModules.values.map { it.shortcut }.filter { it.isNotEmpty() }
    require(rows.size == rows.toSet().size) { "launcher.mux_modules: two modules name the same shortcut" }
    for ((key, menu) in launcher.rail.menus) {
        require(!menu.modules || menu.items.isEmpty()) { "launcher.rail.menus.$key: a menu with modules on takes its rows from mux_modules, so it lists no items" }
    }
}

/** The first days a week can start on, for the habits widget (config.yaml dashboard.week_start). */
val weekStarts = listOf("monday", "sunday")

/**
 * Checks the settings of the D boards' widgets as the files load: every slot of the control
 * wheel names something the launcher has, a shortcut in it has an icon and a short name, and
 * each status button names a menu or a shortcut.
 */
fun checkBoardWidgets(settings: Settings) {
    val dashboard = settings.launcher.dashboard
    val rail = settings.launcher.rail
    val shortcuts = settings.launcher.shortcuts
    val text = settings.text
    val wheel = dashboard.wheel
    val at = "launcher.dashboard"
    require(wheel.ends.size == 2) { "$at.wheel.ends: give two keys, the upper left end and the lower right end" }
    require(wheel.ring.isNotEmpty()) { "$at.wheel.ring is empty" }
    for ((part, keys) in listOf("ring" to wheel.ring, "bar" to wheel.bar, "ends" to wheel.ends)) {
        for (key in keys) {
            val slot = requireNotNull(wheelSlot(key, rail.menus.keys, shortcuts.keys)) {
                "$at.wheel.$part: \"$key\" is not a screen, a menu, a shortcut nor one of back, next, page, new, chrome"
            }
            if (slot is WheelSlot.Shortcut) {
                val icon = requireNotNull(wheel.icons[key] ?: rail.icons[key]) { "$at.wheel.icons has no icon for $key, which stands in the wheel" }
                require(icon in ChromeIcons.tabler) { "$at.wheel.icons.$key: no icon called $icon" }
                require("${key}_short" in text.keys("shortcuts")) { "text.yaml shortcuts has no ${key}_short, the short name for the wheel" }
            }
        }
    }
    for ((name, key) in dashboard.statusButtons) {
        require(key in rail.menus || key in shortcuts) { "$at.status_buttons.$name: \"$key\" is neither a menu nor a shortcut" }
    }
    require(dashboard.weekStart in weekStarts) { "$at.week_start: \"${dashboard.weekStart}\" is not one of $weekStarts" }
    require(dashboard.timerMinutes in 1..240) { "$at.timer_minutes: from 1 to 240" }
}
