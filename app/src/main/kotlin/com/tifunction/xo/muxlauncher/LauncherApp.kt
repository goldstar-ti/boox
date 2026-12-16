package com.tifunction.xo.muxlauncher

import android.app.Application
import org.lsposed.hiddenapibypass.HiddenApiBypass

/**
 * The app as a whole, made once before any screen. An Application class is the place for
 * work that must happen before everything else, and this app has one such job.
 */
class LauncherApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // The Onyx SDK calls classes Boox added to Android (android.onyx...) by reflection.
        // Android blocks reflection on classes outside its public API, so the SDK's calls
        // would fail without this. The empty prefix lifts the block for every class, which
        // is what Onyx's own demo app does.
        HiddenApiBypass.addHiddenApiExemptions("")
    }
}
