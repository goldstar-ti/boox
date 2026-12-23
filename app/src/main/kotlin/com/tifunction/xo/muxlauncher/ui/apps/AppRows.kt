package com.tifunction.xo.muxlauncher.ui.apps

import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.tifunction.xo.muxlauncher.apps.AppPins
import com.tifunction.xo.muxlauncher.apps.allPinned
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tifunction.xo.muxlauncher.apps.AppEntry
import com.tifunction.xo.muxlauncher.apps.AppGroup
import com.tifunction.xo.muxlauncher.apps.AppUse
import com.tifunction.xo.muxlauncher.apps.AppUses
import com.tifunction.xo.muxlauncher.apps.DeviceApps
import com.tifunction.xo.muxlauncher.apps.groupApps
import com.tifunction.xo.muxlauncher.apps.letterMarks
import com.tifunction.xo.muxlauncher.ui.grid.cell
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.home.startSafely
import com.tifunction.xo.muxlauncher.ui.icons.ChromeIcon
import com.tifunction.xo.muxlauncher.ui.screen.LocalWake
import com.tifunction.xo.muxlauncher.ui.widgets.cellsDp
import com.tifunction.xo.muxlauncher.ui.ruleTop
import com.tifunction.xo.muxlauncher.ui.widgets.tap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The apps in their groups, as config.yaml sorts them. Null while the first read runs. */
@Composable
fun rememberAppGroups(): List<AppGroup>? {
    val context = LocalContext.current
    val env = LocalLauncher.current
    val config = env.settings.launcher.apps
    val text = env.settings.text
    // Read again each time the launcher comes to the front, so an app installed meanwhile shows.
    val wake = LocalWake.current
    val groups by produceState<List<AppGroup>?>(null, wake) {
        value = withContext(Dispatchers.IO) {
            groupApps(
                apps = DeviceApps.launchable(context),
                groups = config.groups,
                roles = DeviceApps.roles(context),
                hidden = config.hidden,
                labels = config.labels,
                // The System group on the boards also opens the keyboard and default home settings.
                fixed = mapOf(
                    "input_method" to AppEntry(text.get("apps", "keyboard_settings"), "", action = android.provider.Settings.ACTION_INPUT_METHOD_SETTINGS),
                    "home" to AppEntry(text.get("apps", "home_settings"), "", action = android.provider.Settings.ACTION_HOME_SETTINGS),
                ),
            )
        }
    }
    return groups
}

/**
 * How often each app was opened from the launcher, read again each time the launcher comes
 * back to the front, which is when an app it opened has closed.
 */
@Composable
fun rememberAppUses(): Map<String, AppUse> {
    val context = LocalContext.current
    val wake = LocalWake.current
    val uses by produceState(emptyMap<String, AppUse>(), wake) {
        value = withContext(Dispatchers.IO) { AppUses.read(context) }
    }
    return uses
}

/**
 * One app as a row of 2 cells: its icon and its label, with a rule along the top when [rule]
 * is on. A tap opens it, then calls [onOpened]. [markPinned] off leaves out the Pinned mark,
 * on a list that holds only pinned apps.
 */
@Composable
fun AppRow(entry: AppEntry, modifier: Modifier, onOpened: () -> Unit = {}, rule: Boolean = true, markPinned: Boolean = true) {
    val context = LocalContext.current
    val env = LocalLauncher.current
    val iconPx = (env.cellPx * 1.5f).toInt()
    // The icon is drawn off the main thread the first time, then comes from the cache.
    val icon by produceState(DeviceApps.peek(entry, iconPx), entry) {
        if (value == null) value = withContext(Dispatchers.IO) { DeviceApps.icon(context.packageManager, entry, iconPx) }
    }
    // Kaleido colour is muted, so icons are grey unless config.yaml eink.colour asks for colour.
    val grey = remember(env.settings.launcher.eink.colour) {
        if (env.settings.launcher.eink.colour == "icons") null else ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    val open = {
        AppUses.record(context, entry)
        context.startSafely(DeviceApps.intent(entry))
        onOpened()
    }
    // Press and hold pins the app or unpins it (config.yaml pen.hold_action). A settings entry
    // has no package to pin. An app pinned in config.yaml stays pinned.
    val config = env.settings.launcher
    val canHold = config.pen.holdAction == "pin_menu" && entry.packageName.isNotEmpty()
    val pinned = entry.packageName.isNotEmpty() && entry.packageName in allPinned(config.apps.pinned, AppPins.held(context))
    val source = remember { MutableInteractionSource() }
    Row(
        modifier
            .then(if (rule) Modifier.ruleTop(env.rules.row, env.colours.ink) else Modifier)
            .combinedClickable(
                interactionSource = source,
                indication = null,
                onLongClick = if (canHold) ({ AppPins.toggle(context, entry.packageName) }) else null,
                onClick = open,
            )
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(cellsDp(1.5)), contentAlignment = Alignment.Center) {
            val bitmap = icon
            if (bitmap != null) {
                Image(bitmap.asImageBitmap(), contentDescription = null, colorFilter = grey, modifier = Modifier.size(cellsDp(1.5)))
            } else if (entry.action.isNotEmpty()) {
                ChromeIcon("tune", (env.cellPx * 1.5f).toInt(), env.settings.launcher.icons.tablerStroke, env.colours.ink)
            }
        }
        LText(entry.label, role = "body", modifier = Modifier.weight(1f))
        if (pinned && markPinned) LText(env.settings.text.get("apps", "pinned_mark"), role = "meta")
    }
}

/**
 * A group's title row: its label, the number of apps in it and an arrow, under the group
 * rule, the heaviest line, which opens the group. A tap opens the whole group on the All
 * apps screen.
 */
@Composable
fun GroupTitle(group: AppGroup, onOpen: () -> Unit, modifier: Modifier) {
    val env = LocalLauncher.current
    Row(
        modifier.ruleTop(env.rules.group, env.colours.ink).tap(onOpen).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LText(group.label, role = "label", modifier = Modifier.weight(1f))
        LText(env.settings.text.get("apps", "group_count", mapOf("count" to "${group.apps.size}")), role = "label")
        ChromeIcon("fwd", env.cellPx, env.settings.launcher.icons.tablerStroke, env.colours.ink)
    }
}

/**
 * [apps] down [columns] columns of [rows] app rows, each column [width] cells wide with a cell
 * between columns, from [firstColumn], [firstRow]. No rules between the rows. With [letters]
 * on, each column keeps 2 cells at its left for the letter an app is listed under, shown where
 * a letter starts and at the top of each column.
 */
@Composable
fun AppColumns(
    apps: List<AppEntry>,
    firstColumn: Int,
    firstRow: Int,
    columns: Int,
    width: Int,
    rows: Int,
    letters: Boolean,
    markPinned: Boolean,
) {
    if (rows < 1 || columns < 1) return
    val marks = if (letters) letterMarks(apps.map { it.label }, rows) else emptyList()
    val gutter = if (letters) LETTER_CELLS else 0
    apps.take(columns * rows).forEachIndexed { index, app ->
        val column = firstColumn + (index / rows) * (width + 1)
        val row = firstRow + 2 * (index % rows)
        marks.getOrNull(index)?.let { letter ->
            Box(Modifier.cell(column, row, gutter, 2), contentAlignment = Alignment.Center) {
                LText(letter, role = "subheading")
            }
        }
        AppRow(app, Modifier.cell(column + gutter, row, width - gutter, 2), rule = false, markPinned = markPinned)
    }
}

// The column of letters at the left of each column of apps, in cells.
private const val LETTER_CELLS = 2
