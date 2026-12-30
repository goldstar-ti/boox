package com.tifunction.xo.muxlauncher.ui.browse

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.tifunction.xo.muxlauncher.apps.AppEntry
import com.tifunction.xo.muxlauncher.apps.AppPins
import com.tifunction.xo.muxlauncher.apps.AppUses
import com.tifunction.xo.muxlauncher.apps.DeviceApps
import com.tifunction.xo.muxlauncher.apps.allPinned
import com.tifunction.xo.muxlauncher.browse.Item
import com.tifunction.xo.muxlauncher.browse.Open
import com.tifunction.xo.muxlauncher.browse.appItems
import com.tifunction.xo.muxlauncher.browse.diaryItems
import com.tifunction.xo.muxlauncher.browse.eventItems
import com.tifunction.xo.muxlauncher.browse.muxItems
import com.tifunction.xo.muxlauncher.browse.notebookItems
import com.tifunction.xo.muxlauncher.browse.pictureItems
import com.tifunction.xo.muxlauncher.media.DevicePictures
import com.tifunction.xo.muxlauncher.media.PictureRow
import com.tifunction.xo.muxlauncher.calendar.CalendarLoad
import com.tifunction.xo.muxlauncher.calendar.rememberEvents
import com.tifunction.xo.muxlauncher.ink.InkStore
import com.tifunction.xo.muxlauncher.mux.LocalMux
import com.tifunction.xo.muxlauncher.notes.BooxNotes
import com.tifunction.xo.muxlauncher.notes.Notebook
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.apps.rememberAppGroups
import com.tifunction.xo.muxlauncher.ui.home.NotebookLoad
import com.tifunction.xo.muxlauncher.ui.home.RailScreen
import com.tifunction.xo.muxlauncher.ui.home.dateValues
import com.tifunction.xo.muxlauncher.ui.home.rememberNotebooks
import com.tifunction.xo.muxlauncher.ui.home.startSafely
import com.tifunction.xo.muxlauncher.ui.screen.LocalWake
import com.tifunction.xo.muxlauncher.ui.screen.Navigator
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Everything the Browse page lists, read from each source config.yaml browse.sources names,
 * and the Notes rows, which opening a notebook needs. [reading] is true until the notebooks
 * and the apps, the slow sources, have been read once.
 */
class BrowseItems(val items: List<Item>, val notebooks: Map<String, Notebook>, val reading: Boolean)

/**
 * Reads every source. Each source is read the way its own screen reads it, so the Browse page
 * sees what Home, Tasks, Today and Diary see: the notebooks and apps again each time the
 * launcher comes to the front, μx from its saved lists, the calendar with its permission.
 * [pinsChanged] goes up when an app is pinned or unpinned here, so the apps are read again.
 */
@Composable
fun rememberBrowseItems(pinsChanged: Int): BrowseItems {
    val context = LocalContext.current
    val env = LocalLauncher.current
    val config = env.settings.launcher.browse
    val taxonomy = env.settings.taxonomy
    val zone = ZoneId.systemDefault()
    val sources = config.sources

    val notesLoad = if ("notebooks" in sources) rememberNotebooks() else NotebookLoad.Read(emptyList())
    val rows = (notesLoad as? NotebookLoad.Read)?.rows.orEmpty()
    val notebooks = remember(rows) { notebookItems(rows, taxonomy.separator, taxonomy.foldersFollow) }

    val groups = if ("apps" in sources) rememberAppGroups() else emptyList()
    val apps = remember(groups, pinsChanged) {
        if (groups == null) emptyList()
        else appItems(groups, allPinned(env.settings.launcher.apps.pinned, AppPins.held(context)), AppUses.read(context))
    }

    val pictureRows = if ("pictures" in sources) rememberPictures() else emptyList()
    val pictures = remember(pictureRows) { pictureItems(pictureRows, config.leaveOut, config.pictureKinds) }

    // The saved lists are Compose state, so a sync shows here when it lands.
    val mux = LocalMux.current
    val muxLists = if ("mux" in sources) mux.lists.toMap() else emptyMap()
    val muxRead = remember(muxLists) { muxItems(muxLists, zone) }

    val today = LocalDate.now(zone)
    val events = if ("calendar" in sources) {
        when (val load = rememberEvents(today.minusDays(config.calendarDaysBack.toLong()), today.plusDays(config.calendarDaysAhead.toLong()))) {
            is CalendarLoad.Read -> load.events
            CalendarLoad.NotAllowed -> emptyList()
        }
    } else emptyList()
    val eventRead = remember(events) { eventItems(events, zone) }

    val text = env.settings.text
    val wake = LocalWake.current
    val diaryDates by produceState(emptySet<LocalDate>(), wake) {
        if ("diary" in sources) value = withContext(Dispatchers.IO) { diaryStore(context).dates() }
    }
    val diary = remember(diaryDates) {
        diaryItems(diaryDates, zone) { date -> text.get("browse", "diary_title", dateValues(date.atStartOfDay())) }
    }

    // Each source in the order config.yaml names it.
    val bySource = mapOf("notebooks" to notebooks, "apps" to apps, "pictures" to pictures, "mux" to muxRead, "calendar" to eventRead, "diary" to diary)
    val items = remember(notebooks, apps, pictures, muxRead, eventRead, diary) { sources.flatMap { bySource[it].orEmpty() } }
    val reading = notesLoad is NotebookLoad.Reading || groups == null
    return BrowseItems(items, remember(rows) { rows.associateBy { it.id } }, reading)
}

/**
 * The pictures the media store lists, read again each time the launcher comes to the front.
 * The first time, Android asks the owner to allow access to photos, as the calendar does; if
 * the owner says no, Android does not ask again and the page lists no pictures.
 */
@Composable
private fun rememberPictures(): List<PictureRow> {
    val context = LocalContext.current
    val wake = LocalWake.current
    // Goes up when the owner answers, so the pictures are read straight away.
    var answered by remember { mutableIntStateOf(0) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { answered += 1 }
    LaunchedEffect(Unit) {
        if (!DevicePictures.allowed(context)) ask.launch(DevicePictures.PERMISSION)
    }
    val rows by produceState(emptyList<PictureRow>(), wake, answered) {
        if (DevicePictures.allowed(context)) {
            value = withContext(Dispatchers.IO) { runCatching { DevicePictures.all(context.contentResolver) }.getOrDefault(emptyList()) }
        }
    }
    return rows
}

// The diary's folder, as DiaryScreen keeps it.
private fun diaryStore(context: Context) = InkStore(File(context.getExternalFilesDir(null) ?: context.filesDir, "diary"))

/**
 * Opens [item] in its own app, or on the launcher's own screen for a μx item or a diary page.
 * A notebook no longer in Notes, or an app that is gone, opens nothing.
 */
fun openItem(context: Context, navigator: Navigator, item: Item, notebooks: Map<String, Notebook>) {
    when (val open = item.open) {
        is Open.Notebook -> notebooks[open.notesId]?.let { context.startSafely(BooxNotes.openIntent(it)) }
        is Open.App -> {
            val entry = AppEntry(item.title, open.packageName, open.activity, open.action)
            AppUses.record(context, entry)
            context.startSafely(DeviceApps.intent(entry))
        }
        is Open.File -> context.startSafely(
            Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(open.uri), open.mime)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        // The calendar provider's documented address for a time: content://com.android.calendar/time/<millis>.
        is Open.CalendarTime -> context.startSafely(
            Intent(Intent.ACTION_VIEW)
                .setData(CalendarContract.CONTENT_URI.buildUpon().appendPath("time").appendPath(open.millis.toString()).build())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        is Open.MuxItem -> navigator.go(RailScreen.Tasks)
        is Open.DiaryDay -> navigator.go(RailScreen.Diary)
    }
}
