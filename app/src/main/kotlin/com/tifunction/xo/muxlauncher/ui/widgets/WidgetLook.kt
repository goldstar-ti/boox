package com.tifunction.xo.muxlauncher.ui.widgets

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.tifunction.xo.muxlauncher.dashboard.ColourChoice
import com.tifunction.xo.muxlauncher.dashboard.LineChoice
import com.tifunction.xo.muxlauncher.dashboard.StyleChoice
import com.tifunction.xo.muxlauncher.pattern.PatternLook
import com.tifunction.xo.muxlauncher.pattern.patternLook
import com.tifunction.xo.muxlauncher.settings.DashboardStyleConfig
import com.tifunction.xo.muxlauncher.settings.Settings
import com.tifunction.xo.muxlauncher.ui.LauncherRules
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.Rule
import com.tifunction.xo.muxlauncher.ui.ruleLine
import com.tifunction.xo.muxlauncher.ui.parseColour

/**
 * How a widget is drawn: its border, its header, its lines and its margins, ready to draw. A
 * null line is not drawn.
 *
 * Every widget reads this from [LocalWidgetLook]. A widget on a dashboard gets the look the owner
 * chose for it; every other widget gets the default from config.yaml launcher.dashboard.style,
 * which is the look the launcher always had. That is why a widget's own code never changes when
 * the owner restyles it: the look comes from around it, as a CompositionLocal.
 */
class WidgetLook(
    val border: Rule?,
    // strip, open or none.
    val header: String,
    val headerRule: Rule?,
    val dividers: Rule?,
    val emptyRows: Rule?,
    // Device pixels between the border and the ends of the lines.
    val insetPx: Float,
    // Cells between the border and the words.
    val paddingCells: Double,
    // The patterns behind the widget and on its header. Null draws none.
    val backdrop: PatternLook? = null,
    val headerPattern: PatternLook? = null,
    // The colour of the border, null for the ink; the colour behind the widget, null for none.
    val borderColour: Color? = null,
    val fill: Color? = null,
) {
    /** The same look with no border, for a widget whose border is drawn round it from outside. */
    fun withoutBorder(): WidgetLook = WidgetLook(border = null, header, headerRule, dividers, emptyRows, insetPx, paddingCells, backdrop, headerPattern, borderColour, fill)

    /** Cells the header takes at the top: 2 for a strip or an open title, 0 for none. */
    val headerCells: Int get() = if (header == "none") 0 else 2

    /** Rows of 2 cells that fit in a widget [heightCells] tall, under its header. */
    fun rowsIn(heightCells: Int): Int = maxOf(0, (heightCells - headerCells) / 2)
}

/**
 * The look for [choice] over [defaults]: each line is the kind of line the default names, with
 * the owner's changes of type and width laid over it. With [settings] the owner's background
 * patterns are read too; without, the widget has none.
 */
fun widgetLook(defaults: DashboardStyleConfig, choice: StyleChoice, rules: LauncherRules, cellPx: Int, settings: Settings? = null): WidgetLook {
    // A default of "" draws no line until the owner shows one, which then starts as the frame rule.
    fun line(kind: String, change: LineChoice): Rule? {
        if (change.show == false) return null
        if (kind.isEmpty() && change.show != true) return null
        val base = rules.named(kind.ifEmpty { "frame" })
        if (change.line == null && change.width == null) return base
        val type = change.line?.let(::ruleLine) ?: base.line
        // A dashed or dotted line chosen in place of a solid one takes the pitch of the empty rows: dots every half cell.
        val pitch = if (base.pitchPx > 0f) base.pitchPx else rules.empty.pitchPx.takeIf { it > 0f } ?: (cellPx / 2f)
        return Rule(widthPx = change.width ?: base.widthPx, line = type, pitchPx = pitch)
    }
    val header = choice.header ?: defaults.header
    return WidgetLook(
        border = line(defaults.border, choice.border),
        header = header,
        headerRule = line(defaults.headerRule, choice.headerRule),
        dividers = line(defaults.dividers, choice.dividers),
        emptyRows = line(defaults.emptyRows, choice.emptyRows),
        insetPx = ((choice.inset ?: defaults.inset) * cellPx).toFloat(),
        paddingCells = choice.padding ?: defaults.padding,
        // Both lie behind words, so both are kept at text_cap or lighter. A pattern on the black
        // strip takes the lighter default colour, since a dark one would not show on the ink.
        backdrop = settings?.let { patternLook(choice.backdrop, it, cellPx, underText = true, onInk = false) },
        headerPattern = settings?.let { patternLook(choice.headerPattern, it, cellPx, underText = true, onInk = header == "strip") },
        borderColour = settings?.let { swatchColour(choice.borderColour, it) },
        fill = settings?.let { swatchColour(choice.fill, it) },
    )
}

/** The look of the widgets inside it. Null means the default from config.yaml. */
val LocalWidgetLook = staticCompositionLocalOf<WidgetLook?> { null }

/** The look a widget is drawn with here. */
@Composable
fun currentWidgetLook(): WidgetLook {
    LocalWidgetLook.current?.let { return it }
    val env = LocalLauncher.current
    return widgetLook(env.settings.launcher.dashboard.style, StyleChoice(), env.rules, env.cellPx)
}

/** The colour [choice] names at its opacity, or null when it names no swatch. */
fun swatchColour(choice: ColourChoice, settings: Settings): Color? {
    if (choice.colour.isEmpty() || !settings.palette.has(choice.colour)) return null
    return parseColour(settings.palette.hex(choice.colour)).copy(alpha = ((choice.opacity ?: 100.0) / 100.0).coerceIn(0.0, 1.0).toFloat())
}
