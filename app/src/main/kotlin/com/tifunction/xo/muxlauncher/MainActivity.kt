package com.tifunction.xo.muxlauncher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.tifunction.xo.muxlauncher.settings.loadSettings

// ComponentActivity is the plain base class Compose needs. We avoid AppCompatActivity
// because the launcher uses no AppCompat widgets, so it would only add weight.
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Read the YAML files now. A file that does not parse stops the app here, with the
        // key named in the error, instead of failing later on some screen. Step 4 passes the
        // result to the cell grid.
        loadSettings(applicationContext)

        // A white, empty screen. The cell grid arrives in step 4.
        setContent {
            Box(Modifier.fillMaxSize().background(Color.White))
        }
    }
}
