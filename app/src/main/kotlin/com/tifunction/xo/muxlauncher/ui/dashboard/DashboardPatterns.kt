package com.tifunction.xo.muxlauncher.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import com.tifunction.xo.muxlauncher.dashboard.ColourChoice
import com.tifunction.xo.muxlauncher.dashboard.Dashboard
import com.tifunction.xo.muxlauncher.dashboard.PatternChoice
import com.tifunction.xo.muxlauncher.dashboard.Placement
import com.tifunction.xo.muxlauncher.pattern.PatternLook
import com.tifunction.xo.muxlauncher.pattern.patternLook
import com.tifunction.xo.muxlauncher.pattern.patternScale
import com.tifunction.xo.muxlauncher.pattern.patternSwatch
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.grid.cell
import com.tifunction.xo.muxlauncher.ui.parseColour
import com.tifunction.xo.muxlauncher.ui.pattern.patternBehind
import com.tifunction.xo.muxlauncher.ui.ruleBox
import com.tifunction.xo.muxlauncher.ui.screen.ScreenArea
import com.tifunction.xo.muxlauncher.ui.widgets.OpacityControl
import com.tifunction.xo.muxlauncher.ui.widgets.TabButton
import com.tifunction.xo.muxlauncher.ui.widgets.snapToStep
import com.tifunction.xo.muxlauncher.ui.widgets.WidgetLook
import com.tifunction.xo.muxlauncher.ui.widgets.cellsDp
import com.tifunction.xo.muxlauncher.ui.widgets.tap
import kotlin.math.roundToInt

// Background patterns on a dashboard: where they are drawn, and the rows of the panels that
// choose them. The patterns themselves are in pattern/Pattern.kt and ui/pattern/PatternDraw.kt.
//
// Three places take a pattern, as in μx's Appearance: the dashboard's background (μx's canvas),
// a widget's backdrop (μx's widget backdrop and tiles) and a widget's header (μx's widget title
// bars). The background shows between the widgets only: each widget stands on paper, so no
// background runs under its words. A widget that should have a pattern under it has its own
// backdrop, which is kept light (text_cap in config.yaml).

/** The dashboard's background pattern over its whole [area]. Null draws nothing. */
@Composable
fun DashboardBackground(area: ScreenArea, look: PatternLook?) {
    if (look == null) return
    Box(Modifier.cell(area.firstColumn, area.firstRow, area.columns, area.rows).patternBehind(look))
}

/**
 * What lies under the widget at [spot]: paper over the dashboard's background when it has one
 * ([overBackground]), and the widget's own backdrop. Drawn before the widget, so the widget's
 * words and lines are on top.
 */
@Composable
fun WidgetBackdrop(spot: WidgetSpot, overBackground: Boolean) {
    val look = spot.look.backdrop
    if (look == null && !overBackground) return
    Box(spot.modifier.background(LocalLauncher.current.colours.paper).patternBehind(look))
}

/** The Pattern tab of a widget's panel: the pattern behind the widget, or the one on its header. */
@Composable
internal fun WidgetPatternTab(p: Placement, look: WidgetLook, onChange: (Placement) -> Unit) {
    val text = LocalLauncher.current.settings.text
    var where by remember { mutableStateOf("backdrop") }
    // A widget with no header has only the pattern behind it.
    val target = if (look.header == "none") "backdrop" else where
    if (look.header != "none") {
        ChoiceRow(
            text.get("patterns", "where"),
            listOf("backdrop", "header").map { it to text.get("patterns", "where_$it") },
            target,
            helpFor("pattern_where"),
        ) { where = it }
    }
    if (target == "header") {
        PatternRows(p.style.headerPattern, underText = true, onInk = look.header == "strip") {
            onChange(p.copy(style = p.style.copy(headerPattern = it)))
        }
    } else {
        PatternRows(p.style.backdrop, underText = true, onInk = false) {
            onChange(p.copy(style = p.style.copy(backdrop = it)))
        }
    }
}

/** The background pattern rows at the foot of the Dashboard panel. */
@Composable
internal fun BoardPatternRows(dashboard: Dashboard, onChange: (Dashboard) -> Unit) {
    PanelTitle(LocalLauncher.current.settings.text.get("patterns", "background"))
    PatternRows(dashboard.background, underText = false, onInk = false) { onChange(dashboard.copy(background = it)) }
}

/**
 * The rows that choose one pattern: its strength, its spacing, the direction of lines, its
 * colour, and its kind as a grid of small previews, which takes the rest of the panel. A
 * pattern [underText] is offered no strength above text_cap. [onInk] is a pattern on a black
 * strip, whose default colour is a lighter one.
 */
@Composable
private fun PatternRows(choice: PatternChoice, underText: Boolean, onInk: Boolean, onChange: (PatternChoice) -> Unit) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val config = env.settings.launcher.patterns

    // The strength as an opacity, 0 to 100 per cent. Behind words it is drawn no stronger than
    // text_cap, which the explanation says; the value set is kept as it is.
    SettingGroup(text.get("patterns", "strength"), helpFor(if (underText) "strength_under_text" else "strength")) {
        OpacityControl(
            value = ((choice.strength ?: config.strength) * 100).let { snapToStep(it, 0.0, 100.0, env.settings.launcher.controls.opacity.step) },
            default = config.strength * 100,
            onChange = { onChange(choice.copy(strength = it / 100)) },
            rowHeight = panelRow(),
        )
    }

    ChoiceRow(
        text.get("patterns", "scale"),
        config.scales.map { cellsWords(it) to cellsWords(it) },
        cellsWords(patternScale(choice, config)),
        helpFor("scale"),
    ) { picked -> onChange(choice.copy(scale = config.scales.first { cellsWords(it) == picked })) }

    if (choice.kind == "lines") {
        ChoiceRow(
            text.get("patterns", "angle"),
            config.angles.map { it to text.get("patterns", "angle_$it") },
            choice.angle.takeIf { it in config.angles } ?: config.angle,
            helpFor("angle"),
        ) { onChange(choice.copy(angle = it)) }
    }

    SwatchRows(text.get("patterns", "colour"), patternSwatch(choice, config, env.settings, onInk)) { onChange(choice.copy(colour = it)) }

    KindGrid(choice, underText, onInk) { onChange(choice.copy(kind = it)) }
}


// Swatches a row of the colour picker holds. Twenty swatches make two rows.
private const val SWATCHES_A_ROW = 10

/**
 * Every swatch of the colour system as a small filled box, as the palette draws it (grey unless
 * the settings keep its colour). The chosen one stands inside a heavier frame with paper round it.
 */
@Composable
private fun SwatchRows(label: String, chosen: String, onPick: (String) -> Unit) {
    val env = LocalLauncher.current
    val colours = env.settings.launcher.colours
    val names = (colours.greys.keys + colours.accents.keys).toList()
    names.chunked(SWATCHES_A_ROW).forEachIndexed { index, row ->
        Row(Modifier.fillMaxWidth().height(cellsDp(2)), verticalAlignment = Alignment.CenterVertically) {
            LText(if (index == 0) label else "", role = "label", modifier = Modifier.width(cellsDp(env.settings.launcher.dashboard.panel.label)))
            for (name in row) {
                val picked = name == chosen
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .ruleBox(if (picked) env.rules.group else env.rules.frame, env.colours.ink)
                        .tap { onPick(name) }
                        .padding(if (picked) cellsDp(0.4) else cellsDp(0)),
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(parseColour(env.settings.palette.hex(name)))
                            .ruleBox(env.rules.frame, env.colours.ink),
                    )
                }
            }
            repeat(SWATCHES_A_ROW - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

// A preview tile: cells wide, cells for the picture, and cells for the name under it.
private const val TILE_WIDTH = 5
private const val TILE_PICTURE = 3
private const val TILE_NAME = 2

/**
 * None and every kind, each a small framed preview in the chosen colour and spacing with its
 * name under it. The chosen one has a heavy frame and its name in reverse. The grid takes the
 * room left in the panel; when not every kind fits it pages, with Previous and Next under it.
 * Nothing scrolls.
 */
@Composable
private fun KindGrid(choice: PatternChoice, underText: Boolean, onInk: Boolean, onPick: (String) -> Unit) {
    val env = LocalLauncher.current
    val text = env.settings.text
    val config = env.settings.launcher.patterns
    val entries = listOf("") + config.kinds
    var page by remember { mutableIntStateOf(0) }

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cellPx = env.cellPx.toFloat()
        val widthCells = with(LocalDensity.current) { maxWidth.toPx() } / cellPx
        val heightCells = with(LocalDensity.current) { maxHeight.toPx() } / cellPx
        // A cell between tiles across and between rows down.
        val columns = maxOf(1, ((widthCells + 1) / (TILE_WIDTH + 1)).toInt())
        val tileRows = TILE_PICTURE + TILE_NAME + 1
        val allRows = (entries.size + columns - 1) / columns
        val fitRows = maxOf(1, (heightCells / tileRows).toInt())
        // With every kind on one page there is no pager; otherwise the pager takes 2 cells.
        val rows = if (allRows <= fitRows) allRows else maxOf(1, ((heightCells - 2) / tileRows).toInt())
        val perPage = rows * columns
        val pages = (entries.size + perPage - 1) / perPage
        val shownPage = page.coerceIn(0, pages - 1)

        Column {
            entries.drop(shownPage * perPage).take(perPage).chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(top = cellsDp(1)), horizontalArrangement = Arrangement.spacedBy(cellsDp(1))) {
                    for (kind in row) {
                        // The preview at the strength set for previews, so a faint choice still shows the kind clearly.
                        val look = patternLook(choice.copy(kind = kind), env.settings, env.cellPx, underText, onInk)
                            ?.copy(strength = config.previewStrength.toFloat())
                        KindTile(
                            name = if (kind.isEmpty()) text.get("patterns", "none") else text.get("patterns", "kind_$kind"),
                            look = look,
                            picked = kind == choice.kind.takeIf { it in config.kinds }.orEmpty(),
                            onClick = { onPick(kind) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            if (pages > 1) {
                Row(Modifier.fillMaxWidth().height(cellsDp(2)), verticalAlignment = Alignment.CenterVertically) {
                    TabButton(text.get("patterns", "previous"), selected = false, onClick = { page = (shownPage - 1 + pages) % pages }, modifier = Modifier.weight(1f).fillMaxHeight())
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        LText(text.get("patterns", "page", mapOf("number" to "${shownPage + 1}", "count" to "$pages")), role = "label")
                    }
                    TabButton(text.get("patterns", "next"), selected = false, onClick = { page = (shownPage + 1) % pages }, modifier = Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}

@Composable
private fun KindTile(name: String, look: PatternLook?, picked: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val env = LocalLauncher.current
    Column(modifier.tap(onClick)) {
        // The pattern first and the frame over it, so the frame's edge stays clean.
        Box(
            Modifier
                .fillMaxWidth()
                .height(cellsDp(TILE_PICTURE))
                .patternBehind(look)
                .ruleBox(if (picked) env.rules.group else env.rules.frame, env.colours.ink),
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(cellsDp(TILE_NAME))
                .background(if (picked) env.colours.ink else env.colours.paper),
            contentAlignment = Alignment.Center,
        ) {
            LText(name, role = "label", color = if (picked) env.colours.paper else env.colours.ink)
        }
    }
}

/**
 * A colour setting: [unset] (no colour, or the default) or a swatch, then, once a swatch is
 * chosen, its opacity from 0 to 100 per cent. For the colour behind a widget or a dashboard and
 * the colour of a widget's border (owner, 22 Dec 2026).
 */
@Composable
internal fun ColourRows(label: String, help: String, choice: ColourChoice, unset: String, onChange: (ColourChoice) -> Unit) {
    val text = LocalLauncher.current.settings.text
    SettingGroup(label, help) {
        ChoiceButtons(listOf("" to unset), if (choice.colour.isEmpty()) "" else "-") { onChange(ColourChoice()) }
    }
    SwatchRows("", choice.colour) { onChange(choice.copy(colour = it)) }
    if (choice.colour.isNotEmpty()) {
        SettingGroup(text.get("dashboard", "opacity_of", mapOf("name" to label))) {
            OpacityControl(
                value = choice.opacity ?: 100.0,
                default = 100.0,
                onChange = { onChange(choice.copy(opacity = it)) },
                rowHeight = panelRow(),
            )
        }
    }
}
