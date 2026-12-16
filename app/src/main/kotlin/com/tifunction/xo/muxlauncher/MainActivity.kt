package com.tifunction.xo.muxlauncher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import com.tifunction.xo.muxlauncher.mux.LocalMux
import com.tifunction.xo.muxlauncher.mux.MuxStatus
import com.tifunction.xo.muxlauncher.mux.MuxStore
import com.tifunction.xo.muxlauncher.settings.loadSettings
import com.tifunction.xo.muxlauncher.ui.diary.DiaryScreen
import com.tifunction.xo.muxlauncher.ui.tasks.TasksScreen
import com.tifunction.xo.muxlauncher.ui.today.TodayScreen
import kotlinx.coroutines.delay
import com.tifunction.xo.muxlauncher.ui.LauncherTheme
import com.tifunction.xo.muxlauncher.ui.home.HomeScreen
import com.tifunction.xo.muxlauncher.ui.home.RailScreen
import com.tifunction.xo.muxlauncher.ui.screen.LauncherFrame
import com.tifunction.xo.muxlauncher.ui.screen.LocalWake
import com.tifunction.xo.muxlauncher.ui.screen.ExtraScreen
import com.tifunction.xo.muxlauncher.ui.screen.LocalNavigator
import com.tifunction.xo.muxlauncher.ui.screen.Navigator
import com.tifunction.xo.muxlauncher.ui.apps.AppsScreen
import com.tifunction.xo.muxlauncher.ui.newnotebook.NewNotebookScreen

// ComponentActivity is the plain base class Compose needs. We avoid AppCompatActivity
// because the launcher uses no AppCompat widgets, so it would only add weight.
class MainActivity : ComponentActivity() {

    // The screen the rail has selected, and any screen open over it (see Navigator).
    private val navigator = Navigator()

    // The Mux lists and their saved copies, made once for the life of the activity.
    private val mux by lazy { MuxStore(filesDir) }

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

        setContent {
            LauncherTheme(settings) {
                // Read the saved lists once, then sync on each wake and every sync_minutes after it.
                LaunchedEffect(Unit) { mux.open() }
                // Keyed on whether a sync can run, so signing in starts one at once.
                val canSync = mux.status != MuxStatus.SignedOut && mux.status != MuxStatus.NotSetUp
                LaunchedEffect(wake.intValue, canSync) {
                    if (!settings.launcher.mux.enabled) return@LaunchedEffect
                    while (true) {
                        mux.sync()
                        delay(settings.launcher.mux.syncMinutes * 60_000L)
                    }
                }
                CompositionLocalProvider(LocalWake provides wake.intValue, LocalMux provides mux, LocalNavigator provides navigator) {
                    // Back closes an extra screen, then returns to Home. On Home it does nothing.
                    BackHandler(enabled = navigator.canGoBack) { navigator.back() }

                    // The Boox taskbar along the bottom is a system bar. The grid starts above it.
                    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars)) {
                        LauncherFrame(selected = navigator.screen, onSelect = { navigator.go(it) }) { area ->
                            when (val extra = navigator.extra) {
                                is ExtraScreen.Apps -> AppsScreen(area, extra.group)
                                is ExtraScreen.NewNotebook -> NewNotebookScreen(area, extra.kind)
                                null -> when (navigator.screen) {
                                    RailScreen.Home -> HomeScreen(area)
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

    // The Home key, pressed while the launcher is already open, brings Home back.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) navigator.go(RailScreen.Home)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(SCREEN_KEY, navigator.screen.name)
    }

    private companion object {
        const val SCREEN_KEY = "screen"
    }
}
