package com.tifunction.xo.muxlauncher

import android.app.Application
import android.util.Log
import com.onyx.android.sdk.rx.RxBaseAction
import com.onyx.android.sdk.utils.ResManager
import org.lsposed.hiddenapibypass.HiddenApiBypass

/**
 * The app as a whole, made once before any screen. An Application class is the place for
 * work that must happen before everything else, and this app has two such jobs.
 */
class LauncherApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // The Onyx SDK calls classes Boox added to Android (android.onyx...) by reflection.
        // Android blocks reflection on classes outside its public API, so the SDK's calls
        // would fail without this. The empty prefix lifts the block for every class, which
        // is what Onyx's own demo app does.
        HiddenApiBypass.addHiddenApiExemptions("")

        // The pen SDK (the diary page, ui/diary/InkView.kt) expects these two calls before it
        // is used; Onyx's pen demo makes them in its own Application class. If they fail, the
        // launcher still starts, and the diary page draws without the SDK.
        try {
            ResManager.init(this)
            RxBaseAction.init(this)
        } catch (e: Exception) {
            Log.w("LauncherApp", "The Onyx pen SDK could not be set up", e)
        } catch (e: LinkageError) {
            Log.w("LauncherApp", "The Onyx pen SDK could not be set up", e)
        }
    }
}
