package com.tifunction.xo.muxlauncher.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.tifunction.xo.muxlauncher.settings.RuleConfig
import com.tifunction.xo.muxlauncher.settings.RulesConfig

// Rules are lines drawn inside the component's own cells, never outside them, so a
// component always takes exactly the cells it was given. The caller gives the colour: the
// ink (LocalLauncher.current.colours.ink) for every rule but the header's light one.
//
// Which line to draw is never chosen by a component. It asks for one of the five kinds in
// LauncherRules by what the line stands for, and config.yaml says how that kind looks.

/** How a rule is drawn along its length. */
enum class RuleLine { Solid, Dashed, Dots }

/** One kind of line: its width in device pixels, its line type, and the device pixels from one dash or dot to the next. */
class Rule(val widthPx: Int, val line: RuleLine, val pitchPx: Float)

/** The five kinds of line, from config.yaml launcher.rules. */
class LauncherRules(config: RulesConfig, cellPx: Int) {
    /** The edge of a box or a control. */
    val frame = rule(config.frame, cellPx)

    /** Over the title of a group in a list with no box. */
    val group = rule(config.group, cellPx)

    /** Over a row that holds something. */
    val row = rule(config.row, cellPx)

    /** Over a row with nothing in it. */
    val empty = rule(config.empty, cellPx)

    /** Between the parts of one box or control. */
    val part = rule(config.part, cellPx)

    // SettingsParser has checked the line's name, so valueOf cannot fail here.
    private fun rule(config: RuleConfig, cellPx: Int) = Rule(
        widthPx = config.width,
        line = RuleLine.valueOf(config.line.replaceFirstChar { it.uppercase() }),
        pitchPx = (config.pitch * cellPx).toFloat(),
    )
}

/**
 * Draws [rule] as a band [length] long with its top left corner at [start], across the
 * component or, with [upright], down it.
 *
 * A solid rule is a filled rectangle, which stays sharp on e-ink. A dashed rule is a line
 * with half of each pitch drawn. A dotted rule is the same line with dashes of no length
 * and round ends, which leaves one round dot per pitch. Both start half a gap in, so a dot
 * or a dash never touches the frame at either end.
 */
private fun DrawScope.drawRule(rule: Rule, color: Color, start: Offset, length: Float, upright: Boolean) {
    val width = rule.widthPx.toFloat()
    if (rule.line == RuleLine.Solid) {
        drawRect(color, start, if (upright) Size(width, length) else Size(length, width))
        return
    }
    val pitch = rule.pitchPx
    val from = if (upright) Offset(start.x + width / 2, start.y) else Offset(start.x, start.y + width / 2)
    val to = if (upright) Offset(from.x, from.y + length) else Offset(from.x + length, from.y)
    if (rule.line == RuleLine.Dashed) {
        val effect = PathEffect.dashPathEffect(floatArrayOf(pitch / 2, pitch / 2), phase = pitch * 0.75f)
        drawLine(color, from, to, strokeWidth = width, cap = StrokeCap.Butt, pathEffect = effect)
    } else {
        val effect = PathEffect.dashPathEffect(floatArrayOf(0f, pitch), phase = pitch / 2)
        drawLine(color, from, to, strokeWidth = width, cap = StrokeCap.Round, pathEffect = effect)
    }
}

/** A rule along the top edge. */
fun Modifier.ruleTop(rule: Rule, color: Color): Modifier = drawBehind {
    drawRule(rule, color, Offset.Zero, size.width, upright = false)
}

/** A rule along the bottom edge. */
fun Modifier.ruleBottom(rule: Rule, color: Color): Modifier = drawBehind {
    drawRule(rule, color, Offset(0f, size.height - rule.widthPx), size.width, upright = false)
}

// Drawn over the content, not behind it, so a child with its own background does not hide the rule.
fun Modifier.ruleStart(rule: Rule, color: Color): Modifier = drawWithContent {
    drawContent()
    drawRule(rule, color, Offset.Zero, size.height, upright = true)
}

/** A rule on all four sides. */
fun Modifier.ruleBox(rule: Rule, color: Color): Modifier = drawBehind {
    val w = rule.widthPx.toFloat()
    drawRule(rule, color, Offset.Zero, size.width, upright = false)
    drawRule(rule, color, Offset(0f, size.height - w), size.width, upright = false)
    drawRule(rule, color, Offset.Zero, size.height, upright = true)
    drawRule(rule, color, Offset(size.width - w, 0f), size.height, upright = true)
}
