package com.tifunction.xo.muxlauncher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.Modifier
import com.tifunction.xo.muxlauncher.settings.loadSettings
import com.tifunction.xo.muxlauncher.ui.LauncherTheme
import com.tifunction.xo.muxlauncher.ui.home.HomeScreen

// ComponentActivity is the plain base class Compose needs. We avoid AppCompatActivity
// because the launcher uses no AppCompat widgets, so it would only add weight.
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Read the YAML files now. A file that does not parse stops the app here, with the
        // key named in the error, instead of failing later on some screen.
        val settings = loadSettings(applicationContext)

        setContent {
            LauncherTheme(settings) {
                // The Boox taskbar along the bottom is a system bar. The grid starts above it.
                Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars)) {
                    HomeScreen()
                }
            }
        }
    }
}
