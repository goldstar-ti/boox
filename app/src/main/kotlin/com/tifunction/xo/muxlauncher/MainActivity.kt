package com.tifunction.xo.muxlauncher

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowInsetsController
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import com.tifunction.xo.muxlauncher.apps.AppPins
import com.tifunction.xo.muxlauncher.mux.LocalMux
import com.tifunction.xo.muxlauncher.mux.MuxStatus
import com.tifunction.xo.muxlauncher.mux.MuxStore
import com.tifunction.xo.muxlauncher.settings.Settings
import com.tifunction.xo.muxlauncher.settings.loadSettings
import com.tifunction.xo.muxlauncher.dashboard.DashboardStore
import com.tifunction.xo.muxlauncher.dashboard.hasWheel
import com.tifunction.xo.muxlauncher.ui.dashboard.BoardsScreen
import com.tifunction.xo.muxlauncher.ui.dashboard.HomeDashboard
import com.tifunction.xo.muxlauncher.ui.dashboard.dashboardOnScreen
import com.tifunction.xo.muxlauncher.ui.diary.DiaryScreen
import com.tifunction.xo.muxlauncher.ui.tasks.TasksScreen
import com.tifunction.xo.muxlauncher.ui.today.TodayScreen
import kotlinx.coroutines.delay
import com.tifunction.xo.muxlauncher.ui.LauncherTheme
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.home.HomeScreen
import com.tifunction.xo.muxlauncher.ui.home.RailScreen
import com.tifunction.xo.muxlauncher.ui.screen.LauncherFrame
import com.tifunction.xo.muxlauncher.ui.logo.LogoEditorScreen
import com.tifunction.xo.muxlauncher.ui.newtask.NewTaskScreen
import com.tifunction.xo.muxlauncher.ui.screen.LocalWake
import com.tifunction.xo.muxlauncher.ui.screen.ExtraScreen
import com.tifunction.xo.muxlauncher.ui.screen.LocalNavigator
import com.tifunction.xo.muxlauncher.ui.screen.Navigator
import com.tifunction.xo.muxlauncher.ui.screen.LocalRailPaging
import com.tifunction.xo.muxlauncher.ui.screen.RailPaging
import com.tifunction.xo.muxlauncher.ui.apps.AppsScreen
import com.tifunction.xo.muxlauncher.ui.newnotebook.NewNotebookScreen
import com.tifunction.xo.muxlauncher.ui.search.SearchScreen
import com.tifunction.xo.muxlauncher.ui.browse.BrowseScreen

// ComponentActivity is the plain base class Compose needs. We avoid AppCompatActivity
// because the launcher uses no AppCompat widgets, so it would only add weight.
class MainActivity : ComponentActivity() {

    // The screen the rail has selected, and any screen open over it (see Navigator).
    private val navigator = Navigator()

    // Kept for the key handler, which runs outside Compose.
    private var settings: Settings? = null

    // The Mux lists and their saved copies, made once for the life of the activity.
    private val mux by lazy { MuxStore(filesDir) }

    // The page the rail's Back and Next turn, and the volume keys with them.
    private val paging = RailPaging()

    // Goes up each time the launcher comes back to the front (see LocalWake).
    private val wake = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Turning the tablet makes a new activity. Keep the screen the owner was on.
        savedInstanceState?.getString(SCREEN_KEY)?.let { name ->
            RailScreen.entries.firstOrNull { it.name == name }?.let { navigator.go(it) }
        }

        // Read the YAML files now. A file that does not parse stops the app here, with the
        // key named in the error, instead of failing later on some screen.
        val settings = loadSettings(applicationContext)
        this.settings = settings
        hideSystemBars()
        // Read the apps pinned by hand now, so the first drawing does not have to.
        AppPins.held(applicationContext)

        setContent {
            LauncherTheme(settings) {
                // The dashboards the launcher comes with (the D boards), added once to Boards.
                remember { DashboardStore.seed(applicationContext) { settings.text.get("board_widgets", "preset_$it") } }
                // Read the saved lists once, then sync on each wake and every sync_minutes after it.
                LaunchedEffect(Unit) { mux.open() }
                // Keyed on whether a sync can run, so signing in starts one at once.
                val canSync = mux.status != MuxStatus.SignedOut && mux.status != MuxStatus.NotSetUp
                // With mux.sync_on_wake off, coming back to the front does not start a sync; the
                // timer of sync_minutes still does.
                val wakeKey = if (settings.launcher.mux.syncOnWake) wake.intValue else 0
                LaunchedEffect(wakeKey, canSync) {
                    if (!settings.launcher.mux.enabled) return@LaunchedEffect
                    while (true) {
                        mux.sync()
                        delay(settings.launcher.mux.syncMinutes * 60_000L)
                    }
                }
                CompositionLocalProvider(LocalWake provides wake.intValue, LocalMux provides mux, LocalNavigator provides navigator, LocalRailPaging provides paging) {
                    // Back closes an extra screen, then returns to Home. On Home it does nothing.
                    BackHandler(enabled = navigator.canGoBack) { navigator.back() }

                    // The Boox taskbar along the bottom is a system bar. The grid starts above it.
                    // The paper goes under the taskbar's strip too, before the padding keeps the grid above it.
                    // In full screen (immersive.system_bars) the taskbar is hidden and the grid takes the whole screen;
                    // a taskbar called up by a swipe lies over the screen for a moment and moves nothing.
                    val bars = if (settings.launcher.immersive.systemBars) Modifier else Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    Box(Modifier.fillMaxSize().background(LocalLauncher.current.colours.paper).then(bars)) {
                        // A dashboard may hide the header and the rail (its chrome "none") until the arrow in its corner shows them.
                        val onScreen = dashboardOnScreen(DashboardStore.all(applicationContext), navigator, settings)
                        // A screen opened from it (the Inbox line, all apps) and a search bring the header and the rail back, as the way out.
                        // The logo editor takes the whole screen: no header, no rail, and no corner arrow.
                        val logoEditor = navigator.extra == ExtraScreen.Logo
                        // Editing full screen (the editor's Full screen button) hides them on any dashboard.
                        val editFull = navigator.editing && navigator.editFullScreen && navigator.extra == null && navigator.query.isBlank()
                        val chrome = !logoEditor && !editFull && (onScreen?.chrome != "none" || navigator.chromeShown || navigator.editing ||
                            navigator.extra != null || navigator.query.isNotBlank())
                        LauncherFrame(
                            selected = navigator.screen,
                            onSelect = { navigator.go(it) },
                            chrome = chrome,
                            onShowChrome = { navigator.chromeShown = true },
                            // Edited full screen, the editor's bar is the way out: no corner arrow.
                            chromeArrow = { landscape -> !navigator.editing && (onScreen?.let { !hasWheel(it.placements(landscape)) } ?: true) },
                            cornerArrow = !logoEditor,
                        ) { area ->
                            // A search in the header shows its results in place of the screen.
                            // On the Browse page the search field narrows the page instead.
                            if (navigator.query.isNotBlank() && navigator.extra != ExtraScreen.Browse) {
                                SearchScreen(area, navigator.query)
                                return@LauncherFrame
                            }
                            when (val extra = navigator.extra) {
                                is ExtraScreen.Apps -> AppsScreen(area, extra.group)
                                is ExtraScreen.NewNotebook -> NewNotebookScreen(area, extra.kind)
                                is ExtraScreen.NewTask -> NewTaskScreen(area, extra.inbox)
                                ExtraScreen.Logo -> LogoEditorScreen(area, onClose = { navigator.back() })
                                ExtraScreen.Browse -> BrowseScreen(area, navigator.query)
                                null -> when (navigator.screen) {
                                    RailScreen.Home -> if (settings.launcher.dashboard.home) HomeDashboard(area) else HomeScreen(area)
                                    RailScreen.Boards -> BoardsScreen(area, fullScreen = !chrome)
                                    RailScreen.Tasks -> TasksScreen(area)
                                    RailScreen.Today -> TodayScreen(area)
                                    RailScreen.Diary -> DiaryScreen(area)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        wake.intValue += 1
    }

    // Android shows the bars again after some dialogs and after another app; hide them each time the launcher has the screen.
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemBars()
            com.tifunction.xo.muxlauncher.eink.EinkChoices.looked += 1
        }
    }

    /**
     * config.yaml immersive.system_bars: hides the status bar and the Boox taskbar. A swipe in
     * from the edge shows them for a moment over the screen. The platform's own controller is
     * used, since the app runs on Android 16 only and needs no compatibility library for it.
     */
    private fun hideSystemBars() {
        if (settings?.launcher?.immersive?.systemBars != true) return
        // window.insetsController throws before the window has its view (as in onCreate, before
        // setContent), so ask the view: reading decorView makes it if it is not there yet.
        val controller = window.decorView.windowInsetsController ?: return
        controller.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(android.view.WindowInsets.Type.systemBars())
    }

    // The Home key, pressed while the launcher is already open, brings Home back.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) navigator.go(RailScreen.Home)
    }

    /**
     * The volume keys, and the page keys some covers send, turn the page of the screen's main
     * list when config.yaml paging.volume_keys is on. Down is the next page. With no list
     * showing, the key goes on to Android and changes the volume as usual.
     */
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val loaded = settings
        if (loaded != null && loaded.launcher.paging.volumeKeys) {
            val delta = when (keyCode) {
                KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.KEYCODE_PAGE_DOWN -> 1
                KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_PAGE_UP -> -1
                else -> 0
            }
            if (delta != 0 && paging.turn(delta, loaded.launcher.paging.wrap)) return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(SCREEN_KEY, navigator.screen.name)
    }

    private companion object {
        const val SCREEN_KEY = "screen"
    }
}
