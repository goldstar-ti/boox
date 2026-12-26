package com.tifunction.xo.muxlauncher.ui.screen

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.tifunction.xo.muxlauncher.ui.home.RailScreen

/** A screen the rail has no button for. It opens over a rail screen and Back closes it. */
sealed interface ExtraScreen {
    /** Every app, the apps of one group by its id in config.yaml, or the pinned apps ([PINNED]). */
    data class Apps(val group: String?) : ExtraScreen {
        companion object {
            /** In place of a group id: the apps pinned in config.yaml or by hand. No group can have this id, since "@" is not allowed in one. */
            const val PINNED = "@pinned"
        }
    }

    /** The name builder for a new notebook of [kind] (pen, text or infinite). */
    data class NewNotebook(val kind: String) : ExtraScreen

    /** A new task in μx, or a line for its Inbox when [inbox] is true. */
    data class NewTask(val inbox: Boolean) : ExtraScreen

    /** The logo editor. It takes the whole screen, with no header and no rail. */
    data object Logo : ExtraScreen

    /** The Browse page: everything on the tablet, to group, filter and sort. The header's search field narrows it. */
    data object Browse : ExtraScreen
}

/**
 * Which screen shows. A handful of screens and one level of depth need no navigation
 * library: two values, kept as Compose state so the screen redraws when either changes.
 */
class Navigator {
    var screen by mutableStateOf(RailScreen.Home)
        private set
    var extra by mutableStateOf<ExtraScreen?>(null)
        private set

    /**
     * What is typed in the header's search field. While it holds anything, the search
     * results take the place of the screen; clearing it brings the screen back.
     */
    var query by mutableStateOf("")

    /**
     * The rail menu that is open, as its key in config.yaml and the place of its button from
     * the top of the rail (0 for the first), or null. One menu at a time.
     */
    var menu by mutableStateOf<Pair<String, Int>?>(null)
        private set

    /**
     * Where the open menu stands when a button off the rail opened it (the control wheel): the
     * screen's cell the panel starts at, as column and row. Null when the rail opened it.
     */
    var menuAt by mutableStateOf<Pair<Int, Int>?>(null)
        private set

    /** Goes up each time something asks for the header's search field, which then takes the keyboard. */
    var searchRequest by mutableStateOf(0)
        private set

    /** True while the dashboard on screen is being edited. */
    var editing by mutableStateOf(false)

    /** True while the dashboard is edited full screen, with no header and no rail. Kept until the launcher restarts. */
    var editFullScreen by mutableStateOf(false)

    /** The dashboard the Boards screen shows, by id. Empty shows the first. */
    var board by mutableStateOf("")

    /** True when a dashboard that hides the header and the rail has been asked to show them, until the next screen. */
    var chromeShown by mutableStateOf(false)

    /**
     * The rail over a full-screen dashboard, from the μx logo widget's menu. Pinned keeps it
     * beside the dashboard until it is hidden; shown lays it over the dashboard until the next
     * screen or Back.
     */
    var railPinned by mutableStateOf(false)
    var railShown by mutableStateOf(false)

    /** The rail menu's three rows: "pin", "show" or "hide". */
    fun railMode(mode: String) {
        closeMenu()
        railPinned = mode == "pin"
        railShown = mode == "show"
    }

    /** The widget, by id, the editor opens with selected and its panel open. Null opens it with none. */
    var editTarget by mutableStateOf<String?>(null)
        private set

    /**
     * Where the editor's panel was left on the screen's grid, as column, row, width and height in
     * cells, so it opens there again until the launcher restarts. Null opens it at its default place.
     */
    var editorPanel by mutableStateOf<List<Int>?>(null)

    /** The widget the editor should open with, taken once: a later Edit opens with none. */
    fun takeEditTarget(): String? = editTarget.also { editTarget = null }

    /** A long press on a widget: edits its dashboard with that widget selected and its panel open. */
    fun editWidget(id: String) {
        closeMenu()
        editTarget = id
        editing = true
    }

    /** Starts editing the dashboard on screen. From a screen that is not a dashboard, edits Home. */
    fun edit() {
        editTarget = null
        if (screen != RailScreen.Home && screen != RailScreen.Boards) screen = RailScreen.Home
        extra = null
        query = ""
        closeMenu()
        editing = true
    }

    /** A tap on a rail menu button: opens that menu, or closes it if it is the one open. */
    fun toggleMenu(key: String, index: Int) {
        menu = if (menu?.first == key) null else key to index
        menuAt = null
    }

    /** A tap on a menu button off the rail: opens the menu with its top left at [column], [row] of the screen, or closes it. */
    fun toggleMenuAt(key: String, column: Int, row: Int) {
        if (menu?.first == key) {
            closeMenu()
        } else {
            menu = key to 0
            menuAt = column to row
        }
    }

    fun closeMenu() {
        menu = null
        menuAt = null
    }

    /** Shows the header over a full-screen dashboard and puts the keyboard in its search field. */
    fun startSearch() {
        closeMenu()
        extra = null
        chromeShown = true
        searchRequest += 1
    }

    /** A rail button: go to that screen, closing any extra screen. */
    fun go(to: RailScreen) {
        screen = to
        extra = null
        query = ""
        closeMenu()
        editing = false
        chromeShown = false
        railShown = false
    }

    fun open(to: ExtraScreen) {
        extra = to
        query = ""
        closeMenu()
    }

    /** Back closes an open rail menu first, then ends editing, then hides a header shown over a full-screen dashboard, then a rail shown over it, then clears a search, then closes an extra screen, then returns to Home. */
    fun back() {
        when {
            menu != null -> closeMenu()
            editing -> editing = false
            chromeShown -> chromeShown = false
            railShown -> railShown = false
            query.isNotEmpty() -> query = ""
            extra != null -> extra = null
            else -> screen = RailScreen.Home
        }
    }

    val canGoBack: Boolean get() = menu != null || editing || chromeShown || railShown || query.isNotEmpty() || extra != null || screen != RailScreen.Home
}

val LocalNavigator = staticCompositionLocalOf<Navigator> { error("Navigator is missing above this component") }
