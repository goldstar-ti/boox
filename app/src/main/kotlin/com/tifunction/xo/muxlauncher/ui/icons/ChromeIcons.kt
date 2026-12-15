package com.tifunction.xo.muxlauncher.ui.icons

// Path data for the launcher's own icons (the rail, header and arrows), in the Tabler set,
// 24 x 24 units, drawn as 2-unit strokes with round ends.
//
// Tabler Icons 3.58.0, MIT licence. Copied from design/launcher/tools/icons.json, which the
// design boards are built from, so the app and the boards draw the same shapes. To add one,
// add it to CHROME in tools/match_icons.py, run the matcher, then copy its path here.
// The key is the name the design uses (config.yaml, icons.chrome).
object ChromeIcons {
    val tabler: Map<String, String> = mapOf(
        "tune" to "M12 6a2 2 0 1 0 4 0a2 2 0 1 0 -4 0 M4 6l8 0 M16 6l4 0 M6 12a2 2 0 1 0 4 0a2 2 0 1 0 -4 0 M4 12l2 0 M10 12l10 0 M15 18a2 2 0 1 0 4 0a2 2 0 1 0 -4 0 M4 18l11 0 M19 18l1 0",   // adjustments-horizontal
        "light" to "M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0 M3 12h1m8 -9v1m8 8h1m-9 8v1m-6.4 -15.4l.7 .7m12.1 -.7l-.7 .7m0 11.4l.7 .7m-12.1 -.7l-.7 .7",   // sun
        "regal" to "M3 5a2 2 0 0 1 2 -2h14a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2l0 -14 M3 19h2.25c3.728 0 6.75 -3.134 6.75 -7s3.022 -7 6.75 -7h2.25",   // contrast-2
        "clean" to "M20 11a8.1 8.1 0 0 0 -15.5 -2m-.5 -4v4h4 M4 13a8.1 8.1 0 0 0 15.5 2m.5 4v-4h-4",   // refresh
        "home" to "M5 12l-2 0l9 -9l9 9l-2 0 M5 12v7a2 2 0 0 0 2 2h10a2 2 0 0 0 2 -2v-7 M9 21v-6a2 2 0 0 1 2 -2h2a2 2 0 0 1 2 2v6",   // home
        "today" to "M4 7a2 2 0 0 1 2 -2h12a2 2 0 0 1 2 2v12a2 2 0 0 1 -2 2h-12a2 2 0 0 1 -2 -2l0 -12 M16 3l0 4 M8 3l0 4 M4 11l16 0 M8 15h2v2h-2l0 -2",   // calendar-event
        "diary" to "M6 4h11a2 2 0 0 1 2 2v12a2 2 0 0 1 -2 2h-11a1 1 0 0 1 -1 -1v-14a1 1 0 0 1 1 -1m3 0v18 M13 8l2 0 M13 12l2 0",   // notebook
        "tasks" to "M3.5 5.5l1.5 1.5l2.5 -2.5 M3.5 11.5l1.5 1.5l2.5 -2.5 M3.5 17.5l1.5 1.5l2.5 -2.5 M11 6l9 0 M11 12l9 0 M11 18l9 0",   // list-check, the path of "plan" in icons.json
        "files" to "M5 4h4l3 3h7a2 2 0 0 1 2 2v8a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-11a2 2 0 0 1 2 -2",   // folder
        "back" to "M6 15l6 -6l6 6",   // chevron-up
        "next" to "M6 9l6 6l6 -6",   // chevron-down
        "new" to "M12 5l0 14 M5 12l14 0",   // plus
        "search" to "M3 10a7 7 0 1 0 14 0a7 7 0 1 0 -14 0 M21 21l-6 -6",   // search
        "battery" to "M6 7h11a2 2 0 0 1 2 2v.5a.5 .5 0 0 0 .5 .5a.5 .5 0 0 1 .5 .5v3a.5 .5 0 0 1 -.5 .5a.5 .5 0 0 0 -.5 .5v.5a2 2 0 0 1 -2 2h-11a2 2 0 0 1 -2 -2v-6a2 2 0 0 1 2 -2 M7 10l0 4 M10 10l0 4 M13 10l0 4",   // battery-3
        "fwd" to "M9 6l6 6l-6 6",   // chevron-right
        "prev" to "M15 6l-6 6l6 6",   // chevron-left
        "wifi" to "M12 18l.01 0 M9.172 15.172a4 4 0 0 1 5.656 0 M6.343 12.343a8 8 0 0 1 11.314 0 M3.515 9.515c4.686 -4.687 12.284 -4.687 17 0",   // wifi
        "wifinone" to "M12 18l.01 0",   // wifi-0
        "wifioff" to "M12 18l.01 0 M9.172 15.172a4 4 0 0 1 5.656 0 M6.343 12.343a7.963 7.963 0 0 1 3.864 -2.14m4.163 .155a7.965 7.965 0 0 1 3.287 2 M3.515 9.515a12 12 0 0 1 3.544 -2.455m3.101 -.92a12 12 0 0 1 10.325 3.374 M3 3l18 18",   // wifi-off
        "bluetooth" to "M7 8l10 8l-5 4l0 -16l5 4l-10 8",   // bluetooth
        "bluetoothoff" to "M3 3l18 18 M16.438 16.45l-4.438 3.55v-8m0 -4v-4l5 4l-2.776 2.22m-2.222 1.779l-5 4",   // bluetooth-off
    )
}
