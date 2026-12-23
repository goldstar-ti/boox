package com.tifunction.xo.muxlauncher.settings

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// These classes mirror config.yaml one for one. A property named like the YAML key
// (camelCase here, snake_case there) is filled from that key. There are no default
// values on purpose: if a key is missing from the file, loading fails and says which.
//
// A few settings are either a word or a number in the YAML, such as notebooks_per_page
// ("fit" or 12). Those are Strings here, and the code that uses them decides what to do.

@Serializable
data class ConfigFile(
    val launcher: LauncherConfig,
    val grid: GridConfig,
)

@Serializable
data class LauncherConfig(
    val home: HomeConfig,
    val immersive: ImmersiveConfig,
    val look: LookConfig,
    val colours: ColoursConfig,
    val type: TypeChoiceConfig,
    val size: SizeConfig,
    val rules: RulesConfig,
    val dashboard: DashboardConfig,
    val patterns: PatternsConfig,
    val status: StatusConfig,
    val header: HeaderConfig,
    val icons: IconsConfig,
    val paging: PagingConfig,
    val eink: EinkConfig,
    val pen: PenConfig,
    val notebooks: NotebooksConfig,
    val diary: DiaryConfig,
    val apps: AppsConfig,
    val mux: MuxConfig,
    // The μx modules in menu order, by key, and how the launcher opens each one.
    val muxModules: Map<String, MuxModule>,
    val shortcuts: Map<String, Shortcut>,
    val rail: RailMenus,
    val logoEditor: LogoEditorConfig,
    val controls: ControlsConfig,
    val indicators: IndicatorsConfig,
)

// The indicators (23 Dec 2026). What each key means is written beside it in config.yaml.
@Serializable
data class IndicatorsConfig(
    // What a tap on an indicator runs: a rail menu or a shortcut, by key. Indicators not listed do nothing.
    val taps: Map<String, String>,
    // The dBm at which Wi-Fi signal levels 1 to 4 begin.
    val signalDbm: List<Int>,
)

/** The Indicators widget's starting run, by indicator key. */
@Serializable
data class DashboardIndicatorsConfig(
    val start: List<String>,
    // Cells an item takes in a run drawn as icons, across (width) and down (rows).
    val iconCells: Int,
    val iconRows: Int,
    // Cells an item takes when drawn with words: at least this wide across, this many rows down.
    val wordsCells: Int,
    val wordsRows: Int,
)

// The logo editor (22 Dec 2026). What each key means is written beside it in config.yaml.
@Serializable
data class LogoEditorConfig(
    val guards: LogoGuardsConfig,
    val undoSteps: Int,
    val snap: Double,
    val nudge: Double,
    val sizeStep: Double,
    val percentStep: Int,
    val importMaxKb: Int,
    val thickenMax: Double,
    val penTolerance: Double,
    val shapeFill: String,
    val shapeOpacity: Int,
    val lineWidth: Double,
    val sizes: Map<String, Double>,
    val startShapes: Map<String, String>,
)

@Serializable
data class LogoGuardsConfig(
    val gapWarn: Double,
    val gapStop: Double,
    val angleWarn: Double,
    val contrastMark: Double,
    val contrastMu: Double,
)

@Serializable
data class HomeConfig(
    val concept: String,
    val orientation: String,
    val blocks: List<String>,
)

// Dashboards the owner builds from widgets. What each key means is written beside it in config.yaml.
@Serializable
data class DashboardConfig(
    val home: Boolean,
    val style: DashboardStyleConfig,
    val lineWidths: List<Int>,
    val insets: List<Double>,
    val panel: DashboardPanelConfig,
    val widgets: Map<String, WidgetSizeConfig>,
    val pageWide: Int,
    val dateLines: DateLinesConfig,
    val timeline: TimelineConfig,
    // The μx list each D board widget shows unless its own List option says otherwise, by widget kind.
    val lists: Map<String, String>,
    // monday | sunday: the first day of the habits widget's week.
    val weekStart: String,
    val timerMinutes: Int,
    // What each status button runs (wifi, bluetooth, light): a rail menu or a shortcut, by key.
    val statusButtons: Map<String, String>,
    val indicators: DashboardIndicatorsConfig,
    val wheel: WheelConfig,
)

/** The Date widget's own lines: how many, the type roles and weights offered, and the lines a new one starts with. */
@Serializable
data class DateLinesConfig(
    val max: Int,
    val roles: Map<String, Double>,
    val fill: Double,
    val weights: List<Int>,
    val start: List<com.tifunction.xo.muxlauncher.dashboard.DateLine>,
)

/**
 * The control wheel: what each of its buttons runs. [ring] goes clockwise round the edge from
 * [startAngle] degrees (clockwise from the right-hand side), [bar] along the diagonal bar from
 * its lower left end, and [ends] are the bar's two ends, upper left then lower right. A slot
 * is a key, read as dashboard/Wheel.kt explains; "" leaves its place empty.
 */
@Serializable
data class WheelConfig(
    val ring: List<String>,
    val startAngle: Double,
    val bar: List<String>,
    val ends: List<String>,
    // The icon of a shortcut in the wheel, by its key. A shortcut on the rail may use rail.icons instead.
    val icons: Map<String, String>,
)

// The editor's panel: the size it opens at and the least it can be made, in cells; the height
// of a row of buttons, the gap between settings and the width of the names' column, in cells;
// whether each setting has its explanation; and the share of ink over its paper.
@Serializable
data class DashboardPanelConfig(
    val width: Int,
    val height: Int,
    val minWidth: Int,
    val minHeight: Int,
    val row: Double,
    val gap: Double,
    val label: Double,
    val help: Boolean,
    val tint: Double,
)

// Controls the panels share.
@Serializable
data class ControlsConfig(
    val opacity: SliderConfig,
    val padding: SliderConfig,
)

// A slider's range, the step it lands on, and how far minus and plus move it.
@Serializable
data class SliderConfig(
    val min: Double,
    val max: Double,
    val step: Double,
    val buttonStep: Double,
)

// The look a widget starts with. Each line is a kind under launcher.rules, by name.
@Serializable
data class DashboardStyleConfig(
    val border: String,
    val header: String,
    val headerRule: String,
    val dividers: String,
    val emptyRows: String,
    val inset: Double,
    val padding: Double,
)

// A kind of widget: the size a new one takes and the smallest it can be, each [width, height] in cells.
@Serializable
data class WidgetSizeConfig(
    val size: List<Int>,
    val min: List<Int>,
)

@Serializable
data class TimelineConfig(
    val firstHour: Int,
    val lastHour: Int,
    // A line of the timeline to the sources whose entries go on it.
    val channels: Map<String, List<String>>,
    val comingDays: Int,
)

// Background patterns: the kinds offered, the steps the panels offer, and the defaults.
// What each key means is written beside it in config.yaml.
@Serializable
data class PatternsConfig(
    val kinds: List<String>,
    // Swatch names from colours.
    val colour: String,
    val colourOnInk: String,
    // Shares from 0 to 1.
    val strength: Double,
    val textCap: Double,
    // Cells from one sign or line to the next.
    val scales: List<Double>,
    val scale: Double,
    val angles: List<String>,
    val angle: String,
    // Device pixels.
    val linePx: Int,
    val dotPx: Int,
    val previewStrength: Double,
)

// Full screen: whether the launcher hides Android's status bar and the Boox taskbar.
@Serializable
data class ImmersiveConfig(
    val systemBars: Boolean,
)

@Serializable
data class LookConfig(
    val theme: String,
    // A swatch name from colours.
    val accent: String,
    val hand: String,
    val railWidthDp: Int,
    val unitsPortrait: Int,
    val unitsLandscape: Int,
    val invertSelected: Boolean,
)

// The colour system: twelve greys and eight muted accents, each a swatch with a name.
// Every colour setting names one of them. Palette (Palette.kt) turns a name into the colour
// to draw, and SettingsParser checks the names as the files load.
@Serializable
data class ColoursConfig(
    // False draws each grey as the neutral grey of the same lightness.
    val tintGreys: Boolean,
    // Swatch names for the two colours most of the launcher is drawn in.
    val ink: String,
    val paper: String,
    // Swatch name to its colour, written "#RRGGBB".
    val greys: Map<String, String>,
    val accents: Map<String, String>,
)

// The `type` section of config.yaml: the families used by the earlier boards.
// The roles that the cell-grid design uses are in type.yaml.
@Serializable
data class TypeChoiceConfig(
    val rolesFile: String,
    val display: String,
    val text: String,
    val displayWeight: Int,
    val displayCaps: Boolean,
    // Family name, then axis tag, then value.
    val axes: Map<String, Map<String, Int>>,
)

@Serializable
data class SizeConfig(
    val textScale: Double,
    val chromeScale: Double,
    val touchMin: Int,
)

// The five kinds of line. What each one stands for is written beside it in config.yaml.
@Serializable
data class RulesConfig(
    val frame: RuleConfig,
    val group: RuleConfig,
    val row: RuleConfig,
    val empty: RuleConfig,
    val part: RuleConfig,
)

@Serializable
data class RuleConfig(
    // Device pixels.
    val width: Int,
    // solid, dashed or dots.
    val line: String,
    // Cells from one dash or dot to the next.
    val pitch: Double,
)

@Serializable
data class StatusConfig(
    val show: Boolean,
    val layout: String,
    val dateRows: List<String>,
    val clock: Boolean,
    // The naming strategy would read this as clock24h, so the YAML key is spelled out.
    @SerialName("clock_24h") val clock24h: Boolean,
    val clockUpdate: String,
    val clockRefresh: String,
    val battery: Boolean,
    val batteryForm: String,
)

// The header band as the owner drew it on 15 Dec 2026. The app does not draw this
// layout yet; it still draws the earlier C3 header. These values are read so the file loads.
@Serializable
data class HeaderConfig(
    // light | framed
    val style: String,
    // framed: rows the frame takes, and the dp of its line along the white part.
    val frameRows: Int,
    val frameStroke: Double,
    // Item keys in order, such as date, next, wifi, battery, clock.
    val itemsPortrait: List<String>,
    val itemsLandscape: List<String>,
    // Item key to its width in cells.
    val widths: Map<String, Int>,
    val align: String,
    val divider: String,
    // A swatch name from colours.
    val dividerColour: String,
    // 0 to 1, applied to dividerColour.
    val dividerOpacity: Double,
    val dividerSize: Double,
    val dividerWeight: Int,
    val dividerBeforeFirst: Boolean,
    val clockSize: Double,
    val clockWeight: Int,
    val clockTracking: Double,
    val rule: String,
    // A swatch name from colours, for the rule under the run and the search field's stroke.
    val ruleColour: String,
    val batterySecond: String,
    // The search field's width as a share of the screen's width.
    val searchWidth: Double,
)

@Serializable
data class IconsConfig(
    val show: String,
    val set: String,
    val tablerStroke: Double,
    val phosphorWeight: String,
    val size: Int,
    val matchOrder: List<String>,
    val fallback: String,
    // Package name to the icon chosen for that app.
    val overrides: Map<String, IconChoice>,
    // Role name to its icon in each set.
    val roles: Map<String, IconChoice>,
    // Package name to role name.
    val roleOf: Map<String, String>,
    val brands: Boolean,
    // Launcher chrome: button name to its icon in each set.
    val chrome: Map<String, IconChoice>,
)

// One icon, named in one or both sets. An override may use a label or a file instead.
@Serializable
data class IconChoice(
    val tabler: String? = null,
    val phosphor: String? = null,
    val label: String? = null,
    val file: String? = null,
)

@Serializable
data class PagingConfig(
    // "fit", or a number as text.
    val notebooksPerPage: String,
    val tasksPerPage: String,
    val wrap: Boolean,
    val volumeKeys: Boolean,
    val swipe: Boolean,
)

@Serializable
data class EinkConfig(
    val homeRefresh: String,
    val typingRefresh: String,
    val fullRefreshEvery: Int,
    val fullRefreshOnReturn: Boolean,
    val animations: Boolean,
    val colour: String,
    val frontLight: FrontLightConfig,
)

@Serializable
data class FrontLightConfig(
    val remember: Boolean,
    // The Light menu's presets by name (bright, soft).
    val presets: Map<String, LightPreset>,
    // How far, in points of 0 to 100, the tablet's brightness and warmth may be from a preset for the Light button to name it.
    val matchWithin: Int,
)

/** A front light setting: [brightness] and [warmth] from 0 to 100, as a share of what the tablet allows. */
@Serializable
data class LightPreset(
    val brightness: Int,
    val warmth: Int,
)

/**
 * One thing a rail button or a menu row can do. [open] names the kind (see config.yaml,
 * "shortcuts") and the other fields are the ones that kind reads; the rest stay empty.
 * One class with optional fields keeps the YAML a flat list a person can edit, where a
 * class per kind would need a type tag on every entry.
 */
@Serializable
data class Shortcut(
    val open: String,
    // "package" is a Kotlin keyword, so the name is in backticks. The YAML key is package.
    val `package`: String = "",
    val activity: String = "",
    val link: String = "",
    val id: String = "",
    val action: String = "",
    val receiver: String = "",
    val setting: String = "",
    val onAction: String = "",
    val offAction: String = "",
    val fallback: String = "",
    val preset: String = "",
    val mode: String = "",
    val screen: String = "",
    // For app_category: the kind of app, an Android category such as android.intent.category.APP_BROWSER.
    val category: String = "",
)

/** The top of the rail: the buttons in order, the icon of a shortcut that stands there, and the menus. */
@Serializable
data class RailMenus(
    // strips | title: where the first button starts. See config.yaml rail.start.
    val start: String,
    val top: List<String>,
    val menuWidth: Int,
    val menuRow: Int,
    // Cells the title at the top of an open menu is tall, and the swatch it is drawn in.
    val menuTitle: Int,
    val menuTitleColour: String,
    val icons: Map<String, String> = emptyMap(),
    val menus: Map<String, RailMenu>,
    // What the New button at the foot of the rail opens: a menu, a shortcut, or "" for the
    // New notebook screen (or a Quick notebook when the name builder is off).
    val newButton: String = "",
)

@Serializable
data class RailMenu(
    val icon: String,
    // The shortcuts in the menu, in order. Left out of a menu whose rows come from mux_modules.
    val items: List<String> = emptyList(),
    // True for the μx menu: its rows are the modules of mux_modules, filled in as the files load.
    val modules: Boolean = false,
)

/**
 * One μx module. [open] is native when the launcher has a screen for it, and [shortcut] then
 * names the shortcut that opens that screen; or web when it has none and waits for the web page screen.
 */
@Serializable
data class MuxModule(
    val open: String,
    val shortcut: String = "",
)

/**
 * The settings with the rows of the μx menu filled in: the shortcut of each native module, in
 * the order of mux_modules. It is done once, as the files load, so that the rail, the control
 * wheel and the checks see an ordinary menu. A web module has no row until its page can open.
 */
fun LauncherConfig.withModuleRows(): LauncherConfig {
    val rows = muxModules.values.filter { it.open == "native" }.map { it.shortcut }
    return copy(rail = rail.copy(menus = rail.menus.mapValues { (_, menu) -> if (menu.modules) menu.copy(items = rows) else menu }))
}

@Serializable
data class PenConfig(
    val holdMs: Int,
    val holdAction: String,
    val sideButton: String,
    val hoverPreview: Boolean,
)

@Serializable
data class NotebooksConfig(
    val source: String,
    val exportFolder: String,
    val defaultTab: String,
    val thumbnails: Boolean,
    val newNoteTemplate: String,
    val newGroup: List<String>,
    val nameBuilder: Boolean,
)

@Serializable
data class DiaryConfig(
    val notebookPattern: String,
    val folder: String,
    // "launcher" puts a page to write on in the Diary screen; "notes" opens the day's notebook in Boox Notes.
    val writeIn: String,
    // The width of the pen's line and of the eraser's path, in device pixels.
    val penWidth: Double,
    val eraserWidth: Double,
)

@Serializable
data class AppsConfig(
    val pinned: List<String>,
    val hidden: List<String>,
    // Package name to the label the owner prefers.
    val labels: Map<String, String>,
    val sortAll: String,
    val groups: List<AppGroupConfig>,
    val groupLayout: String,
    val groupOrderWhenCut: String,
)

@Serializable
data class AppGroupConfig(
    val id: String,
    val label: String,
    val match: AppGroupMatch,
    val members: List<String>,
    val rowsPortrait: Int,
    val rowsLandscape: Int,
)

// A group uses whichever of these rules it names. The others stay empty.
@Serializable
data class AppGroupMatch(
    val packagePrefix: List<String> = emptyList(),
    val rest: Boolean = false,
    val roles: List<String> = emptyList(),
)

@Serializable
data class MuxConfig(
    val enabled: Boolean,
    val url: String,
    val mode: String,
    val syncMinutes: Int,
    val syncOnWake: Boolean,
    val offline: String,
    val panels: List<String>,
    val capture: Boolean,
    val webContrast: Boolean,
    val noTickKinds: List<String>,
)

// The cell grid. One cell is cellPx device pixels.
@Serializable
data class GridConfig(
    val cellPx: Int,
    val portrait: GridSize,
    val landscape: GridSize,
    val rowCells: Int,
    val gutterCells: Int,
    val systemBarRows: Int,
    val rail: RailConfig,
    val showOverlay: Boolean,
    // A swatch name from launcher.colours, for the overlay's lines.
    val overlayColour: String,
)

@Serializable
data class GridSize(
    val columns: Int,
    val rows: Int,
)

// Each pair is [width, height] in cells.
@Serializable
data class RailConfig(
    val width: Int,
    val button: List<Int>,
    val newNote: List<Int>,
    val pageCount: List<Int>,
)
