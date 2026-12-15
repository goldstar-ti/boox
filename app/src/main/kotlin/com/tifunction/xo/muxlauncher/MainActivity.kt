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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import com.tifunction.xo.muxlauncher.settings.loadSettings
import com.tifunction.xo.muxlauncher.ui.LauncherTheme
import com.tifunction.xo.muxlauncher.ui.home.HomeScreen
import com.tifunction.xo.muxlauncher.ui.home.RailScreen
import com.tifunction.xo.muxlauncher.ui.screen.LauncherFrame
import com.tifunction.xo.muxlauncher.ui.screen.LocalWake

// ComponentActivity is the plain base class Compose needs. We avoid AppCompatActivity
// because the launcher uses no AppCompat widgets, so it would only add weight.
class MainActivity : ComponentActivity() {

    // The screen the rail has selected. Four screens and no back stack need no navigation
    // library: one value, which Back and the Home key set back to Home.
    private val screen = mutableStateOf(RailScreen.Home)

    // Goes up each time the launcher comes back to the front (see LocalWake).
    private val wake = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Turning the tablet makes a new activity. Keep the screen the owner was on.
        savedInstanceState?.getString(SCREEN_KEY)?.let { name ->
            RailScreen.entries.firstOrNull { it.name == name }?.let { screen.value = it }
        }

        // Read the YAML files now. A file that does not parse stops the app here, with the
        // key named in the error, instead of failing later on some screen.
        val settings = loadSettings(applicationContext)

        setContent {
            LauncherTheme(settings) {
                CompositionLocalProvider(LocalWake provides wake.intValue) {
                    // Back on any other screen returns to Home. On Home it does nothing.
                    BackHandler(enabled = screen.value != RailScreen.Home) { screen.value = RailScreen.Home }

                    // The Boox taskbar along the bottom is a system bar. The grid starts above it.
                    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars)) {
                        LauncherFrame(selected = screen.value, onSelect = { screen.value = it }) { area ->
                            when (screen.value) {
                                RailScreen.Home -> HomeScreen(area)
                                RailScreen.Today, RailScreen.Tasks, RailScreen.Diary -> {}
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
        if (intent.hasCategory(Intent.CATEGORY_HOME)) screen.value = RailScreen.Home
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(SCREEN_KEY, screen.value.name)
    }

    private companion object {
        const val SCREEN_KEY = "screen"
    }
}
