package com.tifunction.xo.muxlauncher.eink

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The refresh mode and the light shortcut the owner last chose from the rail's menus, held as
 * Compose state so the rail's buttons show them the moment a menu row is tapped. One object for
 * the app, like DashboardStore, since the menus and the rail are drawn apart.
 *
 * The tablet is asked as well (Onyx.refreshMode, Onyx.lightOn), but its answer can lag or stay
 * at an older mode, which is why the rail showed Fast whatever was chosen (owner, 22 Dec 2026).
 * Neither is kept past a restart of the launcher: the rail then goes back to what the tablet reports.
 */
object EinkChoices {
    /** The refresh mode last set, a name from [refreshModes], or null before any. */
    var refresh by mutableStateOf<String?>(null)

    /** The key of the light shortcut last run (such as light_bright), or null before any. */
    var light by mutableStateOf<String?>(null)

    /**
     * Goes up each time the launcher's window gets the focus back. The Boox control centre is
     * drawn over the launcher without pausing it, so onResume (LocalWake) does not see it close;
     * the rail reads the light and the refresh mode again on this as well.
     */
    var looked by mutableStateOf(0)
}
