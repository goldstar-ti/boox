package com.tifunction.xo.muxlauncher.calendar

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.tifunction.xo.muxlauncher.ui.screen.LocalWake
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What reading the calendar gave: not allowed, or the events. */
sealed interface CalendarLoad {
    data object NotAllowed : CalendarLoad
    data class Read(val events: List<Event>) : CalendarLoad
}

/**
 * The events from [from] to [to], read again each time the launcher comes back to the front.
 * The first time, Android asks the owner to allow calendar access. If the owner says no,
 * Android does not ask again and the widgets say calendar access is off.
 */
@Composable
fun rememberEvents(from: LocalDate, to: LocalDate): CalendarLoad {
    val context = LocalContext.current
    val wake = LocalWake.current
    // Goes up when the owner answers, so the events are read straight away.
    var answered by remember { mutableIntStateOf(0) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { answered += 1 }

    LaunchedEffect(Unit) {
        if (!DeviceCalendar.allowed(context)) ask.launch(Manifest.permission.READ_CALENDAR)
    }

    val load by produceState<CalendarLoad>(CalendarLoad.Read(emptyList()), from, to, wake, answered) {
        value = if (!DeviceCalendar.allowed(context)) {
            CalendarLoad.NotAllowed
        } else {
            withContext(Dispatchers.IO) {
                CalendarLoad.Read(DeviceCalendar.between(context.contentResolver, from, to, ZoneId.systemDefault()))
            }
        }
    }
    return load
}
