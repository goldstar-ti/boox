package com.tifunction.xo.muxlauncher.ui.widgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tifunction.xo.muxlauncher.ui.LText
import com.tifunction.xo.muxlauncher.ui.LocalLauncher
import com.tifunction.xo.muxlauncher.ui.icons.ChromeIcon

/**
 * A view's title line, 2 cells tall and open (no box, no band): the title on the left and,
 * on the right, a word, or a pager when [onPrevious] and [onNext] are given. As view_title(),
 * pager3() and word3() draw it on the C3 boards.
 */
@Composable
fun ViewTitle(
    title: String,
    right: String,
    modifier: Modifier = Modifier,
    previousLabel: String = "",
    nextLabel: String = "",
    onPrevious: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
) {
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LText(title, role = "heading", modifier = Modifier.weight(1f))
        val pager = onPrevious != null && onNext != null
        if (pager) ArrowButton("prev", previousLabel, onPrevious)
        if (right.isNotEmpty()) {
            LText(right, role = "numeral", sizeDp = 13.0, modifier = Modifier.padding(horizontal = 4.dp))
        }
        if (pager) ArrowButton("fwd", nextLabel, onNext)
    }
}

/** An arrow button of 2 x 2 cells with a 1-cell icon and no box. */
@Composable
fun ArrowButton(icon: String, label: String, onClick: (() -> Unit)?) {
    val env = LocalLauncher.current
    Box(
        Modifier
            .size(cellsDp(2))
            .tap(onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        ChromeIcon(icon, env.cellPx, env.settings.launcher.icons.tablerStroke, Color.Black)
    }
}
