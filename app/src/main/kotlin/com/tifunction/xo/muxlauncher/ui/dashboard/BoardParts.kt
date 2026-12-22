package com.tifunction.xo.muxlauncher.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.icons.ChromeIcon
import com.tifunction.xo.muxlauncher.ui.widgets.cellsDp
import com.tifunction.xo.muxlauncher.ui.widgets.tap

// The parts the D boards' widgets share: pills, round buttons and the count in a circle.
// The D boards draw rounded shapes where the rest of the launcher draws boxes; the outlines
// are the frame rule's width (config.yaml rules.frame), so they read as the launcher's lines.

/** A shape with fully round ends: the clock, the headings, the capture field, the battery. */
val PillShape = RoundedCornerShape(percent = 50)

/** The frame rule's width as dp, for an outline drawn round a rounded shape. */
@Composable
fun frameDp(): Dp = with(LocalDensity.current) { LocalLauncher.current.rules.frame.widthPx.toDp() }

/** An outline of the frame rule in the ink, round [shape]. */
@Composable
fun Modifier.outline(shape: Shape): Modifier = border(frameDp(), LocalLauncher.current.colours.ink, shape)

/** A number in a circle: ink on paper beside an ink heading ([onInk]), paper on ink beside an open one. */
@Composable
fun CountBadge(count: Int, onInk: Boolean, diameter: Dp = cellsDp(1.25)) {
    val env = LocalLauncher.current
    Box(
        Modifier.size(diameter).background(if (onInk) env.colours.paper else env.colours.ink, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        LText(
            env.settings.text.get("board_widgets", "count", mapOf("count" to "$count")),
            role = "label",
            color = if (onInk) env.colours.ink else env.colours.paper,
            sizeDp = diameter.value * 0.55,
            weight = 800.0,
        )
    }
}

/** A heading in a pill: paper words on ink and the count beside them, as "TASKS DUE TODAY 4". A tap on it calls [onClick]. */
@Composable
fun HeadingPill(title: String, count: Int?, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    val env = LocalLauncher.current
    Row(
        modifier.background(env.colours.ink, PillShape).tap(onClick).padding(start = cellsDp(0.8), end = cellsDp(0.3)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(cellsDp(0.6)),
    ) {
        LText(title, role = "subheading", color = env.colours.paper, weight = 800.0)
        if (count != null) CountBadge(count, onInk = true)
    }
}

/** A heading in small capitals with no pill, as "HABITS THIS WEEK". */
@Composable
fun BoardHeading(title: String, modifier: Modifier = Modifier, right: String = "") {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        LText(title, role = "subheading", weight = 800.0)
        if (right.isNotEmpty()) LText(right, role = "meta")
    }
}

/**
 * A round button [diameter] across: an icon over a short label in small capitals, either of
 * which may be left out. [filled] draws it in ink with paper on it, otherwise it is paper with
 * an outline. [description] is what a screen reader says.
 */
@Composable
fun RoundButton(
    icon: String?,
    label: String?,
    filled: Boolean,
    diameter: Dp,
    description: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
    iconShare: Float = if (label.isNullOrEmpty()) 0.5f else 0.4f,
) {
    val env = LocalLauncher.current
    val fore = if (filled) env.colours.paper else env.colours.ink
    val iconPx = with(LocalDensity.current) { (diameter * iconShare).roundToPx() }
    Box(
        modifier
            .size(diameter)
            .background(if (filled) env.colours.ink else env.colours.paper, shape)
            .then(if (filled) Modifier else Modifier.outline(shape))
            .tap(onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (icon != null) ChromeIcon(icon, iconPx, env.settings.launcher.icons.tablerStroke, fore)
            if (!label.isNullOrEmpty()) {
                LText(label, role = "label", color = fore, sizeDp = (diameter.value * 0.16).coerceAtLeast(7.0), trackingEm = 0.02)
            }
        }
    }
}
