package com.tifunction.xo.muxlauncher.ui.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * The page the rail's Back and Next buttons turn, and its count between them. The rail
 * stands apart from every screen, so the screen's main list tells it what to turn: on Home
 * the notebooks, on All apps the apps. The volume keys turn the same page
 * (config.yaml paging.volume_keys).
 *
 * One list at a time is enough, so this is one value in Compose state, not a registry.
 */
class RailPaging {
    var current by mutableStateOf<RailPage?>(null)
        private set

    fun show(page: RailPage) {
        current = page
    }

    /** Clears the page if [owner] is the one showing, so a screen that closes takes its count with it. */
    fun clear(owner: Any) {
        if (current?.owner === owner) current = null
    }

    /** Turns the page by [delta] (-1 or 1). False when no list is showing, so a key press goes on to Android. */
    fun turn(delta: Int, wrap: Boolean): Boolean {
        val page = current ?: return false
        val to = turnPage(page.page, page.pages, delta, wrap)
        if (to != page.page) page.onTurn(to)
        return true
    }
}

/** A list's place: [page] of [pages], from 1, and what to call with the page to turn to. */
class RailPage(val owner: Any, val page: Int, val pages: Int, val onTurn: (Int) -> Unit)

/**
 * The page after turning [delta] pages from [page] of [pages]. Past either end it stays put,
 * unless [wrap] is on (config.yaml paging.wrap), when Next on the last page goes to the first
 * and Back on the first goes to the last. Pure, for the tests.
 */
fun turnPage(page: Int, pages: Int, delta: Int, wrap: Boolean): Int {
    if (pages <= 1) return 1
    val to = page + delta
    return when {
        to in 1..pages -> to
        !wrap -> to.coerceIn(1, pages)
        to < 1 -> pages
        else -> 1
    }
}

val LocalRailPaging = staticCompositionLocalOf<RailPaging> { error("RailPaging is missing above this component") }

/**
 * Hands this list's page to the rail while the calling component is on screen. Call it from
 * the screen's main list, with the page it shows and how to turn it.
 */
@Composable
fun ShowOnRail(page: Int, pages: Int, onTurn: (Int) -> Unit) {
    val paging = LocalRailPaging.current
    // An object of our own that lives as long as the caller does, to know whose page it is.
    val owner = remember { Any() }
    SideEffect { paging.show(RailPage(owner, page, pages, onTurn)) }
    DisposableEffect(owner) { onDispose { paging.clear(owner) } }
}
