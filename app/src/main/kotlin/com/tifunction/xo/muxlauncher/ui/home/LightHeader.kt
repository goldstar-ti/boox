package com.tifunction.xo.muxlauncher.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.grid.cell

// The band the owner drew on 15 Dec 2026: the logo, the run with the clock at its end, the
// light rule under the run, and the search field under the logo.
@Composable
fun LightHeader(layout: HomeLayout, run: List<Pair<String, Int>>) = LightHeader(layout.lightHeader(), run)

/** The same band in the bounds of [layout], which may be a widget's and not the screen's. */
@Composable
fun LightHeader(layout: LightHeaderLayout, run: List<Pair<String, Int>>) {
    val header = LocalLauncher.current.settings.launcher.header

    HeaderLogo(Modifier.cell(layout.logoColumn, layout.bandRow, layout.logoWidth, layout.logoRows))

    run.forEachIndexed { index, (key, column) ->
        HeaderItem(
            key = key,
            first = index == 0,
            column = column,
            row = layout.bandRow,
            modifier = Modifier.cell(column, layout.bandRow, header.widths.getValue(key), layout.bandRows),
        )
    }

    when (header.rule) {
        "items" -> {
            // From the first item to the end of the band, so the rule runs under the clock too.
            val start = run.firstOrNull()?.second
            val end = layout.bandLastColumn + 1
            if (start != null && end > start) {
                ItemsRule(Modifier.cell(start, layout.clearRow, end - start, 1))
            }
        }
        "band" -> BandRule(
            Modifier.cell(layout.bandFirstColumn, layout.clearRow, layout.bandLastColumn - layout.bandFirstColumn + 1, 1),
        )
    }

    SearchField(Modifier.cell(layout.searchColumn, layout.searchRow, layout.searchWidth, 2))
}
