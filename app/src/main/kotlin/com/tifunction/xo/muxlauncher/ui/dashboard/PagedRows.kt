package com.tifunction.xo.muxlauncher.ui.dashboard

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.unit.Constraints
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.widgets.TabButton

/**
 * The panel's settings a page at a time. Nothing scrolls, and a tab with many settings (the
 * Indicators widget's Options) ran past the panel's foot. [content] emits one node per setting
 * (a SettingGroup); each is measured at its own height, the settings are cut into pages that fit,
 * and when there is more than one page a pager row stands at the foot. A setting is never split.
 * [key] names what is shown, so a new tab or widget starts at its first page.
 *
 * SubcomposeLayout is used because the pages depend on the settings' measured heights, which a
 * plain Column cannot tell its parent before it lays them out.
 */
@Composable
fun PagedRows(key: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val text = LocalLauncher.current.settings.text
    var page by remember(key) { mutableIntStateOf(0) }
    val rowHeight = panelRow()

    SubcomposeLayout(modifier) { constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val loose = Constraints(minWidth = width, maxWidth = width)
        val rows = subcompose("rows", content).map { it.measure(loose) }
        val pagerHeight = rowHeight.roundToPx()
        val pages = settingPages(rows.map { it.height }, height, pagerHeight)
        val shown = page.coerceIn(0, pages.size - 1)

        val pager = if (pages.size > 1) {
            subcompose("pager") {
                Row(Modifier.fillMaxWidth().height(rowHeight), verticalAlignment = Alignment.CenterVertically) {
                    TabButton(text.get("dashboard", "add_previous"), selected = false, onClick = { page = (shown - 1 + pages.size) % pages.size }, modifier = Modifier.weight(1f).fillMaxHeight())
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        LText(text.get("dashboard", "add_page", mapOf("page" to "${shown + 1}", "pages" to "${pages.size}")), role = "label")
                    }
                    TabButton(text.get("dashboard", "add_next"), selected = false, onClick = { page = (shown + 1) % pages.size }, modifier = Modifier.weight(1f).fillMaxHeight())
                }
            }.map { it.measure(Constraints.fixed(width, pagerHeight)) }
        } else emptyList()

        layout(width, height) {
            var y = 0
            for (index in pages[shown]) {
                rows[index].place(0, y)
                y += rows[index].height
            }
            // The pager at the foot, so it stays in one place from page to page.
            pager.forEach { it.place(0, height - pagerHeight) }
        }
    }
}

/**
 * The settings, by their [heights], cut into pages of at most [room] pixels: all on one page when
 * they fit, otherwise pages of [room] less the [pager]'s height. A setting taller than a page takes
 * a page of its own. Each page lists the indexes of its settings. A plain function for the tests.
 */
fun settingPages(heights: List<Int>, room: Int, pager: Int): List<List<Int>> {
    if (heights.isEmpty()) return listOf(emptyList())
    if (heights.sum() <= room) return listOf(heights.indices.toList())
    val pageRoom = maxOf(1, room - pager)
    val pages = mutableListOf<MutableList<Int>>()
    var used = 0
    for ((index, h) in heights.withIndex()) {
        if (pages.isEmpty() || (used + h > pageRoom && pages.last().isNotEmpty())) {
            pages.add(mutableListOf())
            used = 0
        }
        pages.last().add(index)
        used += h
    }
    return pages
}
