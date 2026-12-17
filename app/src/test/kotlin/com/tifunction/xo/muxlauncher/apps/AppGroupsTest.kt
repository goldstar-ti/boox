package com.tifunction.xo.muxlauncher.apps

import com.tifunction.xo.muxlauncher.settings.AppGroupConfig
import com.tifunction.xo.muxlauncher.settings.AppGroupMatch
import com.tifunction.xo.muxlauncher.ui.apps.appGrid
import com.tifunction.xo.muxlauncher.ui.screen.ScreenArea
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppGroupsTest {

    // Generic sample apps.
    private val notes = AppEntry("Notes", "com.onyx.notes", "Main")
    private val reader = AppEntry("Reader", "com.onyx.reader", "Main")
    private val maps = AppEntry("Maps", "org.example.maps", "Main")
    private val chat = AppEntry("chat", "org.example.chat", "Main")
    private val keys = AppEntry("Keys", "org.example.keys", "Main")
    private val settings = AppEntry("Settings", "com.android.settings", "Main")

    private fun group(id: String, match: AppGroupMatch, members: List<String> = emptyList()) =
        AppGroupConfig(id, id, match, members, rowsPortrait = 8, rowsLandscape = 8)

    // The same rules as config.yaml: Boox by prefix, the rest, then System by role.
    private val groups = listOf(
        group("boox", AppGroupMatch(packagePrefix = listOf("com.onyx."))),
        group("apps", AppGroupMatch(rest = true)),
        group("system", AppGroupMatch(roles = listOf("settings", "input_method", "home"))),
    )
    private val roles = mapOf("input_method" to setOf("org.example.keys"), "settings" to setOf("com.android.settings"))

    private fun ids(result: List<AppGroup>, id: String) = result.single { it.id == id }.apps.map { it.packageName }

    @Test
    fun appsFollowTheRulesAndTheRestGroupTakesWhatIsLeft() {
        val result = groupApps(listOf(notes, reader, maps, chat, keys, settings), groups, roles)
        assertEquals(listOf("com.onyx.notes", "com.onyx.reader"), ids(result, "boox"))
        // Sorted by label without regard to case: chat before Maps.
        assertEquals(listOf("org.example.chat", "org.example.maps"), ids(result, "apps"))
        // The rest group comes before System in the list, but System's roles still win.
        assertEquals(listOf("org.example.keys", "com.android.settings"), ids(result, "system"))
    }

    @Test
    fun membersOverrideTheRulesAndHiddenAppsAreLeftOut() {
        val withMember = groups.map { if (it.id == "system") it.copy(members = listOf("org.example.maps")) else it }
        val result = groupApps(listOf(notes, maps, chat), withMember, roles, hidden = listOf("org.example.chat"))
        assertEquals(listOf("org.example.maps"), ids(result, "system"))
        assertEquals(emptyList<String>(), ids(result, "apps"))
    }

    @Test
    fun labelsReplaceAnAppsOwnAndFixedEntriesJoinByRole() {
        val keyboard = AppEntry("Keyboard", "", action = "open.keyboard.settings")
        val result = groupApps(listOf(notes), groups, roles, labels = mapOf("com.onyx.notes" to "Notebooks"), fixed = mapOf("input_method" to keyboard))
        assertEquals("Notebooks", result.single { it.id == "boox" }.apps.single().label)
        assertEquals(listOf(keyboard), result.single { it.id == "system" }.apps)
    }

    @Test
    fun groupsFitTheirColumnAndALaterGroupWithNoRoomIsLeftOff() {
        // 14 cells: Apps wants 4 rows (10 cells), System gets its title and one row.
        assertEquals(listOf(4, 1), fitGroups(14, listOf(4, 3)))
        // A group with room for its title only gets 0 rows; one with no room at all is left off.
        assertEquals(listOf(6, 0, null), fitGroups(16, listOf(6, 2, 2)))
        val fits = fitGroups(15, listOf(6, 2, 2))
        assertEquals(6, fits[0])
        assertNull(fits[1])
    }

    @Test
    fun allAppsGridFitsBothWays() {
        for ((area, expected) in listOf(
            ScreenArea(false, 2, 56, 8, 75) to 4,
            ScreenArea(true, 2, 76, 8, 55) to 5,
        )) {
            val grid = appGrid(area, area.firstRow + 4)
            assertEquals(expected, grid.columns)
            assertTrue(grid.columns * (grid.width + 1) - 1 <= area.columns)
            assertTrue(area.firstRow + 4 + 2 * grid.rows - 1 <= area.lastRow)
        }
    }
}
