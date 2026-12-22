package com.tifunction.xo.muxlauncher.ui.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.tifunction.xo.muxlauncher.settings.SliderConfig
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.ruleBottom

// A number set by a slider, with minus and plus beside it, a box to type the exact value, and
// Reset. Reset is always there, so the row never changes shape; it is grey and takes no tap
// while the value is already the default. The owner asked for this on 22 Dec 2026 for every
// opacity setting; the widget panel uses it for a widget's width and height too.
//
// Nothing animates: a tap or a drag on the slider moves the mark straight to the pen.

/** An opacity in per cent, with the range and steps of config.yaml controls.opacity. */
@Composable
fun OpacityControl(value: Double, default: Double, onChange: (Double) -> Unit, rowHeight: Dp = cellsDp(2), label: String = "") {
    val config = LocalLauncher.current.settings.launcher.controls.opacity
    SliderControl(value, default, config, onChange, rowHeight, label, unit = LocalLauncher.current.settings.text.get("controls", "percent"))
}

/**
 * The slider, minus, plus, the box and Reset for [value] in the range of [config]. [unit] is
 * written after the box, as "%". Wide enough, it is one row of [rowHeight]; narrower than
 * 20 cells, the slider takes a row of its own over the buttons. A [label], when given, is written
 * over it.
 */
@Composable
fun SliderControl(
    value: Double,
    default: Double,
    config: SliderConfig,
    onChange: (Double) -> Unit,
    rowHeight: Dp = cellsDp(2),
    label: String = "",
    unit: String = "",
) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val latest by rememberUpdatedState(onChange)
    fun set(next: Double) {
        val snapped = snapToStep(next, config.min, config.max, config.step)
        if (snapped != value) latest(snapped)
    }
    val atDefault = snapToStep(default, config.min, config.max, config.step) == value

    @Composable
    fun Slider(modifier: Modifier) = SliderTrack(value, config, label, modifier) { set(it) }

    @Composable
    fun Buttons(modifier: Modifier, sliderInRow: Boolean) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(cellsDp(0.25))) {
            TabButton(text.get("controls", "minus"), selected = false, onClick = { set(value - config.buttonStep) }, modifier = Modifier.width(cellsDp(2.5)).fillMaxHeight(), enabled = value > config.min)
            if (sliderInRow) Slider(Modifier.weight(1f).fillMaxHeight())
            TabButton(text.get("controls", "plus"), selected = false, onClick = { set(value + config.buttonStep) }, modifier = Modifier.width(cellsDp(2.5)).fillMaxHeight(), enabled = value < config.max)
            if (!sliderInRow) Box(Modifier.weight(1f))
            NumberBox(value, unit, Modifier.width(cellsDp(4.5)).fillMaxHeight()) { set(it) }
            TabButton(text.get("controls", "reset"), selected = false, onClick = { set(default) }, modifier = Modifier.width(cellsDp(4)).fillMaxHeight(), enabled = !atDefault)
        }
    }

    Column(Modifier.fillMaxWidth()) {
        if (label.isNotEmpty()) LText(label, role = "label")
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val wide = maxWidth >= cellsDp(20)
            if (wide) {
                Buttons(Modifier.fillMaxWidth().height(rowHeight), sliderInRow = true)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(cellsDp(0.25))) {
                    Slider(Modifier.fillMaxWidth().height(rowHeight))
                    Buttons(Modifier.fillMaxWidth().height(rowHeight), sliderInRow = false)
                }
            }
        }
    }
}

/**
 * The slider itself: a line in the row rule's width, the part up to the value in the group
 * rule's width, and a black mark at the value. A tap puts the value there; a drag follows the pen.
 */
@Composable
private fun SliderTrack(value: Double, config: SliderConfig, label: String, modifier: Modifier, onValue: (Double) -> Unit) {
    val env = LocalLauncher.current
    val latest by rememberUpdatedState(onValue)
    val ink = env.colours.ink
    val thin = env.rules.row.widthPx.toFloat()
    val thick = env.rules.group.widthPx.toFloat()
    val markWidth = env.cellPx * 0.6f
    Canvas(
        modifier
            .semantics { contentDescription = env.settings.text.get("controls", "slider", mapOf("name" to label, "value" to sliderWords(value))) }
            .pointerInput(config) {
                // The mark's half width is kept clear at each end, so 0 and the most are both easy to reach.
                fun at(x: Float): Double {
                    val span = (size.width - markWidth).coerceAtLeast(1f)
                    return valueAt((x - markWidth / 2) / span, config.min, config.max, config.step)
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    latest(at(down.position.x))
                    drag(down.id) { change ->
                        change.consume()
                        latest(at(change.position.x))
                    }
                }
            },
    ) {
        val span = size.width - markWidth
        val y = size.height / 2
        val x = markWidth / 2 + span * fractionOf(value, config.min, config.max)
        drawLine(ink, Offset(markWidth / 2, y), Offset(size.width - markWidth / 2, y), strokeWidth = thin)
        drawLine(ink, Offset(markWidth / 2, y), Offset(x, y), strokeWidth = thick)
        val markHeight = size.height * 0.7f
        drawRect(ink, topLeft = Offset(x - markWidth / 2, y - markHeight / 2), size = Size(markWidth, markHeight))
    }
}

/**
 * The value as a number the owner can type over. It is read when the owner presses Done on the
 * keyboard or leaves the box; a value that is not a number puts the last good one back.
 */
@Composable
private fun NumberBox(value: Double, unit: String, modifier: Modifier, onValue: (Double) -> Unit) {
    val env = LocalLauncher.current
    val focus = LocalFocusManager.current
    // Starts again from the value whenever it changes from outside (the slider, minus, plus, Reset).
    var typed by remember(value) { mutableStateOf(sliderWords(value)) }
    // Leaving the box reads it, but only once the owner has been in it.
    var focused by remember { mutableStateOf(false) }
    fun commit() {
        val number = readTyped(typed)
        if (number != null) onValue(number) else typed = sliderWords(value)
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).fillMaxHeight().ruleBottom(env.rules.row, env.colours.ink), contentAlignment = Alignment.CenterEnd) {
            BasicTextField(
                value = typed,
                onValueChange = { typed = it },
                singleLine = true,
                textStyle = env.type.style("title").copy(color = env.colours.ink, textAlign = TextAlign.End),
                cursorBrush = SolidColor(env.colours.ink),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    commit()
                    focus.clearFocus()
                }),
                modifier = Modifier.fillMaxWidth().onFocusChanged {
                    if (focused && !it.isFocused) commit()
                    focused = it.isFocused
                },
            )
        }
        if (unit.isNotEmpty()) LText(unit, role = "label")
    }
}
