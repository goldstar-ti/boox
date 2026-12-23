package com.tifunction.xo.muxlauncher.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color

// Rules are lines drawn inside the component's own cells, never outside them, so a
// component always takes exactly the cells it was given. The caller gives the colour: the
// ink (LocalLauncher.current.colours.ink) for every rule but the header's light one.

fun Modifier.ruleBottom(rulePx: Int, color: Color): Modifier = drawBehind {
    drawRect(color, Offset(0f, size.height - rulePx), Size(size.width, rulePx.toFloat()))
}

// Drawn over the content, not behind it, so a child with its own background (a selected
// rail button) does not hide the rule.
fun Modifier.ruleStart(rulePx: Int, color: Color): Modifier = drawWithContent {
    drawContent()
    drawRect(color, Offset.Zero, Size(rulePx.toFloat(), size.height))
}

/** A rule on all four sides. */
fun Modifier.ruleBox(rulePx: Int, color: Color): Modifier = drawBehind {
    val r = rulePx.toFloat()
    drawRect(color, Offset.Zero, Size(size.width, r))
    drawRect(color, Offset(0f, size.height - r), Size(size.width, r))
    drawRect(color, Offset.Zero, Size(r, size.height))
    drawRect(color, Offset(size.width - r, 0f), Size(r, size.height))
}
