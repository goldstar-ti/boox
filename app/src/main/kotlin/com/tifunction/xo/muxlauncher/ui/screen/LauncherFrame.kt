package com.tifunction.xo.muxlauncher.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import com.tifunction.xo.muxlauncher.ui.widgets.ArrowButton
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.grid.CellGrid
import com.tifunction.xo.muxlauncher.ui.grid.cell
import com.tifunction.xo.muxlauncher.ui.home.FramedHeader
import com.tifunction.xo.muxlauncher.ui.home.FramedHeaderLayout
import com.tifunction.xo.muxlauncher.ui.home.HomeLayout
import com.tifunction.xo.muxlauncher.ui.home.LightHeader
import com.tifunction.xo.muxlauncher.ui.home.Rail
import com.tifunction.xo.muxlauncher.ui.home.RailMenuPanel
import com.tifunction.xo.muxlauncher.ui.home.RailScreen
import com.tifunction.xo.muxlauncher.ui.home.headerRunKeys
import com.tifunction.xo.muxlauncher.ui.home.packHeaderRun

/**
 * The cells a screen has for its own content: under the header, left of the rail and above
 * the Boox taskbar. Columns and rows count from 1 and both ends are included.
 *
 * [titleLastColumn] is where a view title at the right of the screen may end. The rail can
 * start under the title row (config.yaml rail.start: strips), and then the title runs on over
 * the rail to the screen's right edge. Otherwise it is [lastColumn].
 */
data class ScreenArea(
    val landscape: Boolean,
    val firstColumn: Int,
    val lastColumn: Int,
    val firstRow: Int,
    val lastRow: Int,
    val titleLastColumn: Int = lastColumn,
) {
    val columns get() = lastColumn - firstColumn + 1
    val rows get() = lastRow - firstRow + 1

    /** How many cells wide a view title starting at [column] is, when it ends at the right of the screen. */
    fun titleWidth(column: Int) = titleLastColumn - column + 1
}

/**
 * The row the rail starts on, for config.yaml rail.start. [firstRow] is the screen's first row,
 * the view title's. strips: two rows under it, level with the widgets' black strips.
 * title: one row under it, so the first button's top is level with the title's text, which
 * stands in the middle of its two rows.
 */
fun railFirstRow(start: String, firstRow: Int): Int = if (start == "title") firstRow + 1 else firstRow + 2

/**
 * Goes up by one each time the launcher comes back to the front. A component that shows
 * something another app can change (the notebook list) reads it again when this changes.
 */
val LocalWake = compositionLocalOf { 0 }

/**
 * What every screen has: the header and the rail, on one cell grid. [content] places the
 * screen's own components on the same grid, inside the [ScreenArea] it is given.
 */
@Composable
fun LauncherFrame(
    selected: RailScreen,
    onSelect: (RailScreen) -> Unit,
    chrome: Boolean = true,
    onShowChrome: () -> Unit = {},
    // Whether a full-screen dashboard has the corner arrow, by orientation (true for landscape).
    // A dashboard with a control wheel has none: the wheel has its own way back to the header.
    chromeArrow: (Boolean) -> Boolean = { true },
    // Off for a screen that fills the screen and has its own way out, such as the logo editor.
    cornerArrow: Boolean = true,
    content: @Composable (ScreenArea) -> Unit,
) {
    val env = LocalLauncher.current
    val settings = env.settings

    BoxWithConstraints(Modifier.fillMaxSize().background(env.colours.paper)) {
        // Wider than tall means landscape: 80 x 60 cells instead of 60 x 80.
        val landscape = constraints.maxWidth > constraints.maxHeight
        // In full screen no status bar covers the top rows, so none are kept clear.
        val grid = if (settings.launcher.immersive.systemBars) settings.grid.copy(systemBarRows = 0) else settings.grid
        val layout = HomeLayout(landscape, grid, settings.launcher.header.searchWidth)
        // Rows the screen really has. The Boox taskbar takes a few rows off the bottom.
        val rows = constraints.maxHeight / env.cellPx

        val header = settings.launcher.header
        val framed = header.style == "framed"
        val keys = headerRunKeys(landscape)
        val frame = FramedHeaderLayout(layout, header.frameRows, header.widths.getValue("clock"))

        // Where each item of the header run starts, packed to the right. In the framed header
        // the clock has its own block, so it leaves the run and the run ends before that block.
        val run = if (framed) {
            packHeaderRun(keys - "clock", header.widths, lastColumn = frame.runLastColumn, firstColumn = frame.runFirstColumn)
        } else {
            packHeaderRun(keys, header.widths, lastColumn = layout.bandLastColumn, firstColumn = layout.runFirstColumn)
        }

        val railStart = settings.launcher.rail.start
        val area = if (!chrome) {
            // A dashboard that fills the screen: no header, no rail, every cell.
            ScreenArea(landscape = landscape, firstColumn = 1, lastColumn = layout.columns, firstRow = 1, lastRow = rows)
        } else ScreenArea(
            landscape = landscape,
            firstColumn = layout.bandFirstColumn,
            lastColumn = layout.bandLastColumn,
            firstRow = layout.contentRow(framed, header.frameRows),
            lastRow = rows,
            // With the rail under the title row, a title runs on to the screen's right edge.
            titleLastColumn = if (railStart == "strips") layout.columns else layout.bandLastColumn,
        )

        // config.yaml paging.swipe: a sideways swipe of three cells or more turns the rail's
        // page, right to left for the next. Off by default, so a pen stroke never turns a page.
        val paging = LocalRailPaging.current
        val swipe = settings.launcher.paging.swipe
        val wrap = settings.launcher.paging.wrap
        val swipeModifier = if (!swipe) {
            Modifier
        } else {
            Modifier.pointerInput(wrap) {
                var travel = 0f
                detectHorizontalDragGestures(
                    onDragStart = { travel = 0f },
                    onDragEnd = {
                        if (abs(travel) >= 3 * env.cellPx) paging.turn(if (travel < 0) 1 else -1, wrap)
                    },
                ) { _, amount -> travel += amount }
            }
        }

        CellGrid(
            cellPx = env.cellPx,
            modifier = Modifier.fillMaxSize().then(swipeModifier),
            mirrored = settings.launcher.look.hand == "left",
            overlay = if (settings.grid.showOverlay) env.colours.overlay else null,
        ) {
            if (!chrome) {
                if (!cornerArrow) {
                    content(area)
                    return@CellGrid
                }
                // The rail from the μx logo widget's menu: pinned, the dashboard stops a cell
                // short of it; shown, it lies over the dashboard's right edge.
                val navigator = LocalNavigator.current
                val railOn = navigator.railPinned || navigator.railShown
                content(if (navigator.railPinned) area.copy(lastColumn = layout.bandLastColumn) else area)
                if (railOn) {
                    Rail(
                        selected = selected,
                        onSelect = onSelect,
                        modifier = Modifier.cell(layout.railColumn, 1, layout.railWidth, rows).background(env.colours.paper),
                    )
                }
                // The way back to the header and the rail: a small arrow in the top corner on the rail's side, over the dashboard.
                if (!railOn && chromeArrow(landscape)) {
                    Box(Modifier.cell(layout.columns - 1, 1, 2, 2).background(env.colours.paper), contentAlignment = Alignment.Center) {
                        ArrowButton("prev", settings.text.get("dashboard", "show_chrome"), onShowChrome)
                    }
                }
                // A menu the control wheel opened, over the dashboard.
                RailMenuPanel(railColumn = layout.railColumn, railFirstRow = 1, columns = layout.columns, lastRow = rows)
                return@CellGrid
            }
            if (framed) {
                FramedHeader(frame, run, showClock = "clock" in keys)
            } else {
                LightHeader(layout, run)
            }

            // config.yaml rail.start: level with the widgets' black strips, or one row higher.
            val railRow = railFirstRow(railStart, area.firstRow)
            Rail(
                selected = selected,
                onSelect = onSelect,
                modifier = Modifier.cell(layout.railColumn, railRow, layout.railWidth, rows - railRow + 1),
            )

            content(area)

            // The open rail menu, last so that it is drawn over the screen.
            RailMenuPanel(railColumn = layout.railColumn, railFirstRow = railRow, columns = layout.columns, lastRow = rows)
        }
    }
}
