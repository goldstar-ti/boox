package com.tifunction.xo.muxlauncher.ui.logo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.tifunction.xo.muxlauncher.logo.GuardFinding
import com.tifunction.xo.muxlauncher.logo.LogoGuards
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.widgets.cellsDp

// Under the stage: the checks on the version being edited (μx's guards, on every design), and
// the logo at the sizes it is drawn at, on paper and on the ink.

/** Cells the sizes take: a label over the header's logo, with room round it. */
private const val SIZES_CELLS = 6

@Composable
fun LogoChecksAndSizes(state: LogoEditorState, layout: LogoEditorLayout) {
    val settings = LocalLauncher.current.settings
    val model = state.model
    val findings = remember(model, settings) {
        LogoGuards.check(model, guardLimits(settings)) { editorResolver(settings, it) }
    }
    // The sizes show when two lines of checks still fit beside them.
    val sizesShown = layout.belowRows >= SIZES_CELLS + 6
    val lineRows = ((layout.belowRows - (if (sizesShown) SIZES_CELLS else 0) - 2) / 2).coerceAtLeast(1)
    PanelHeading(le("checks"))
    if (findings.isEmpty()) {
        PanelNote(le("checks_none"))
    } else {
        // Stops first: they are what keeps a version from going live.
        val sorted = findings.sortedBy { if (it.stop) 0 else 1 }
        val shown = if (sorted.size > lineRows) sorted.take(lineRows - 1) else sorted
        for (f in shown) PanelNote(findingWords(f))
        if (shown.size < sorted.size) PanelNote(le("checks_more", mapOf("count" to (sorted.size - shown.size).toString())))
    }
    if (sizesShown) Sizes(state)
}

/** One finding as a line: whether it stops or warns, which design, and the message. */
@Composable
fun findingWords(f: GuardFinding): String {
    val values = f.values.toMutableMap()
    values["part"]?.let { values["part"] = le("part_$it") }
    return le(
        "check_line",
        mapOf(
            "kind" to le(if (f.stop) "check_stop" else "check_warn"),
            "design" to le("design_" + f.design.name.lowercase()),
            "message" to le("guard_${f.key}", values),
        ),
    )
}

/** The logo as the header draws it, on paper and on the ink, then at each size in config.yaml. */
@Composable
private fun Sizes(state: LogoEditorState) {
    val env = LocalLauncher.current
    val settings = env.settings
    val header = settings.type.logo.heightCells
    Row(
        Modifier.fillMaxWidth().padding(top = cellsDp(0.5)),
        horizontalArrangement = Arrangement.spacedBy(cellsDp(1)),
        verticalAlignment = Alignment.Bottom,
    ) {
        Sample(le("size_header"), state, header, LogoGround.PAPER)
        Sample(le("size_header"), state, header, LogoGround.INK)
        for ((name, cells) in settings.launcher.logoEditor.sizes) Sample(le("size_$name"), state, cells, LogoGround.PAPER)
    }
}

@Composable
private fun Sample(label: String, state: LogoEditorState, cells: Double, ground: LogoGround) {
    val env = LocalLauncher.current
    val back = if (ground == LogoGround.INK) env.colours.ink else env.colours.paper
    Column(horizontalAlignment = Alignment.Start) {
        Box(Modifier.height(cellsDp(1.5)), contentAlignment = Alignment.CenterStart) { LText(label, role = "meta") }
        Box(Modifier.background(back).padding(cellsDp(0.5))) {
            LogoDrawing(state.model, ground, (cells * env.cellPx).toInt())
        }
    }
}
