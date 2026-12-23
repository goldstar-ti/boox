package com.tifunction.xo.muxlauncher.ui.logo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpSize
import com.tifunction.xo.muxlauncher.logo.LogoModel
import com.tifunction.xo.muxlauncher.logo.LogoStore
import com.tifunction.xo.muxlauncher.logo.design
import com.tifunction.xo.muxlauncher.logo.headerOps
import com.tifunction.xo.muxlauncher.logo.identityModel
import com.tifunction.xo.muxlauncher.settings.Settings
import com.tifunction.xo.muxlauncher.ui.LocalLauncher

// The μx wordmark in the header: the micro sign, then the x. Since the logo editor (22 Dec
// 2026) it draws the version that is live, which is the identity until the owner makes
// another one live. The identity draws as the header always drew it (see LogoTest).

/** The logo's three identity colours as Compose colours (type.yaml logo.full), kept for LauncherColours. */
class LogoColours(val mu: Color, val arms: Color, val bar: Color)

/** The identity as the header draws it: type.yaml's mu_weight thickens the micro sign. */
fun identityFor(settings: Settings): LogoModel = identityModel(settings.type.logo.muWeight)

/**
 * Draws the live logo [heightPx] tall on [ground], in the design the rule picks for that
 * ground (see designFor). Its width follows from the drawing. type.yaml logo.form "mark"
 * leaves the micro sign out.
 */
@Composable
fun MuxLogo(heightPx: Int, ground: LogoGround, modifier: Modifier = Modifier) {
    val settings = LocalLauncher.current.settings
    val context = LocalContext.current
    // LogoStore holds Compose state, so the header redraws the moment a version goes live.
    val model = LogoStore.all(context.applicationContext).liveModel(identityFor(settings))
    LogoDrawing(model, ground, heightPx, modifier)
}

/** Draws [model] as the header would, [heightPx] tall: the editor's sizes preview uses it too. */
@Composable
fun LogoDrawing(model: LogoModel, ground: LogoGround, heightPx: Int, modifier: Modifier = Modifier) {
    val settings = LocalLauncher.current.settings
    val key = designFor(settings, ground)
    val showMu = settings.type.logo.form != "mark"
    val (prepared, view) = remember(model, key, ground, showMu, settings) {
        val (ops, box) = headerOps(model.design(key), logoResolver(settings, ground), showMu)
        prepare(ops) to box
    }
    val pxPerUnit = heightPx / view.h.toFloat()
    val widthPx = view.w.toFloat() * pxPerUnit
    val size = with(LocalDensity.current) { DpSize(widthPx.toDp(), heightPx.toDp()) }
    Canvas(modifier.size(size)) {
        drawLogo(prepared, view, pxPerUnit)
    }
}
