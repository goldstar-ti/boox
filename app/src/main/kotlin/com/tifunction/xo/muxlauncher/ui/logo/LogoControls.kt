package com.tifunction.xo.muxlauncher.ui.logo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.tifunction.xo.muxlauncher.logo.num2
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.ruleBottom
import com.tifunction.xo.muxlauncher.ui.ruleBox
import com.tifunction.xo.muxlauncher.ui.widgets.TabButton
import com.tifunction.xo.muxlauncher.ui.widgets.cellsDp
import com.tifunction.xo.muxlauncher.ui.widgets.tap

// The rows the logo editor's panels are made of. Each is whole cells tall: a button row 3 cells,
// which is about 8 mm on the panel and easy to hit with a finger, a heading 2. Numbers change
// with minus and plus buttons rather than sliders: a slider needs a steady drag, which a pen on
// e-ink, with no live feedback, does badly.

/** Cells a row of buttons is tall. */
const val ROW_CELLS = 3

/** A greyed control that does nothing: Undo with nothing to undo. */
fun Modifier.dim(off: Boolean): Modifier = if (off) alpha(0.35f) else this

/** A heading over a row rule. */
@Composable
fun PanelHeading(words: String) {
    val env = LocalLauncher.current
    Box(Modifier.fillMaxWidth().height(cellsDp(2)).ruleBottom(env.rules.row, env.colours.ink), contentAlignment = Alignment.CenterStart) {
        LText(words, role = "subheading")
    }
}

/** A line of words, such as the locked message or "Point 2 of 4". */
@Composable
fun PanelNote(words: String, cells: Int = 2) {
    Box(Modifier.fillMaxWidth().height(cellsDp(cells)), contentAlignment = Alignment.CenterStart) {
        LText(words, role = "body")
    }
}

/** One button in a row of [ButtonGrid]. */
data class PanelButton(val label: String, val selected: Boolean = false, val enabled: Boolean = true, val onClick: () -> Unit)

/** Buttons [perRow] to a row, each row 3 cells tall. A short last row keeps the same button width. */
@Composable
fun ButtonGrid(buttons: List<PanelButton>, perRow: Int) {
    val n = perRow.coerceAtLeast(1)
    for (row in buttons.chunked(n)) {
        Row(Modifier.fillMaxWidth().height(cellsDp(ROW_CELLS))) {
            for (b in row) {
                TabButton(
                    label = b.label,
                    selected = b.selected,
                    onClick = { if (b.enabled) b.onClick() },
                    modifier = Modifier.weight(1f).fillMaxHeight().dim(!b.enabled),
                )
            }
            repeat(n - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** A label, then values side by side: the one in use is black. */
@Composable
fun ChoiceRow(label: String, values: List<Pair<String, String>>, chosen: String, onPick: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().height(cellsDp(ROW_CELLS)), verticalAlignment = Alignment.CenterVertically) {
        LText(label, role = "label", modifier = Modifier.width(cellsDp(7)))
        for ((value, words) in values) {
            TabButton(label = words, selected = value == chosen, onClick = { onPick(value) }, modifier = Modifier.weight(1f).fillMaxHeight())
        }
    }
}

/** A setting that is on or off, as two buttons. */
@Composable
fun ToggleRow(label: String, on: Boolean, onWords: String, offWords: String, onChange: (Boolean) -> Unit) {
    ChoiceRow(label, listOf("on" to onWords, "off" to offWords), if (on) "on" else "off") { onChange(it == "on") }
}

/**
 * A number with minus and plus buttons a [step] apart, kept from [min] to [max]. The value is
 * shown with up to two decimals, as the model keeps it.
 */
@Composable
fun StepperRow(label: String, value: Double, step: Double, min: Double, max: Double, minus: String, plus: String, onChange: (Double) -> Unit) {
    Row(Modifier.fillMaxWidth().height(cellsDp(ROW_CELLS)), verticalAlignment = Alignment.CenterVertically) {
        LText(label, role = "label", modifier = Modifier.weight(1f))
        TabButton(minus, selected = false, onClick = { onChange((value - step).coerceIn(min, max)) }, modifier = Modifier.width(cellsDp(3)).fillMaxHeight())
        Box(Modifier.width(cellsDp(5)).fillMaxHeight(), contentAlignment = Alignment.Center) {
            LText(num2(value), role = "title")
        }
        TabButton(plus, selected = false, onClick = { onChange((value + step).coerceIn(min, max)) }, modifier = Modifier.width(cellsDp(3)).fillMaxHeight())
    }
}

/**
 * A colour setting: its label, then the colour in a framed box 8 cells wide, or the words for a
 * logo role or none. A tap opens the colour picker.
 */
@Composable
fun PaintRow(label: String, colour: Color?, words: String?, onOpen: () -> Unit) {
    val env = LocalLauncher.current
    Row(Modifier.fillMaxWidth().height(cellsDp(ROW_CELLS)).tap(onOpen), verticalAlignment = Alignment.CenterVertically) {
        LText(label, role = "label", modifier = Modifier.weight(1f))
        Box(
            Modifier.width(cellsDp(8)).fillMaxHeight().padding(vertical = cellsDp(0.25))
                .background(colour ?: env.colours.paper)
                .ruleBox(env.rules.frame, env.colours.ink),
            contentAlignment = Alignment.Center,
        ) {
            if (words != null) {
                Box(Modifier.background(env.colours.paper).padding(horizontal = cellsDp(0.25))) {
                    LText(words, role = "label")
                }
            }
        }
    }
}

/** A line of text the owner types, kept when they press Done on the keyboard. */
@Composable
fun NameRow(label: String, value: String, onValue: (String) -> Unit, onDone: () -> Unit) {
    val env = LocalLauncher.current
    Row(Modifier.fillMaxWidth().height(cellsDp(ROW_CELLS)), verticalAlignment = Alignment.CenterVertically) {
        LText(label, role = "label", modifier = Modifier.width(cellsDp(5)))
        Box(Modifier.weight(1f).fillMaxHeight().ruleBottom(env.rules.row, env.colours.ink), contentAlignment = Alignment.CenterStart) {
            BasicTextField(
                value = value,
                onValueChange = onValue,
                singleLine = true,
                textStyle = env.type.style("title").copy(color = env.colours.ink),
                cursorBrush = SolidColor(env.colours.ink),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onDone() }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
