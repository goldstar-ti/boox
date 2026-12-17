package com.tifunction.xo.muxlauncher.notes

import com.tifunction.xo.muxlauncher.settings.NamePreset
import com.tifunction.xo.muxlauncher.settings.TaxonomyFile
import com.tifunction.xo.muxlauncher.ui.newnotebook.NewNotebookLayout
import com.tifunction.xo.muxlauncher.ui.screen.ScreenArea
import com.charleskorn.kaml.Yaml
import com.charleskorn.kaml.YamlConfiguration
import com.charleskorn.kaml.YamlNamingStrategy
import java.io.File
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NameBuilderTest {

    // The shipped taxonomy.yaml, whose entries are generic samples.
    private val taxonomy = Yaml(configuration = YamlConfiguration(strictMode = true, yamlNamingStrategy = YamlNamingStrategy.SnakeCase))
        .decodeFromString(TaxonomyFile.serializer(), File("../design/launcher/yaml/taxonomy.yaml").readText()).taxonomy
    private val now = LocalDateTime.of(2026, 12, 13, 9, 5)

    @Test
    fun everyLevelPickedMakesTheNameOnTheBoard() {
        val name = buildName(taxonomy, NamePicks("Study", "Kotlin course", "Meeting", "date"), now)
        assertEquals("Study / Kotlin course / Meeting 2026-12-13", name)
    }

    @Test
    fun unpickedLevelsDropOutWithTheirSeparator() {
        assertEquals("Study / Notes 2026-12-13", buildName(taxonomy, NamePicks(area = "Study", kind = "Notes"), now))
        // No stamp picked: the stamp level's default, the date.
        assertEquals("Home / Garden", buildName(taxonomy, NamePicks(area = "Home", topic = "Garden", stamp = "none"), now))
    }

    @Test
    fun numberStampsArePaddedAndMixWithDates() {
        val stamps = taxonomy.levels.stamp.entries
        assertEquals("07", stampText(stamps.single { it.id == "number" }, now, 7))
        assertEquals("12-13 03", stampText(stamps.single { it.id == "date_number" }, now, 3))
        assertEquals("", stampText(stamps.single { it.id == "none" }, now, 1))
    }

    private fun row(id: String, title: String, parent: String?, type: Int = NOTEBOOK_TYPE) =
        Notebook(id, parent, title, type, pageCount = 1, createdAt = 0, updatedAt = 0, status = STATUS_IN_USE, favorite = 0)

    @Test
    fun foldersAreFoundOneInsideTheOther() {
        val rows = listOf(
            row("f1", "Study", null, FOLDER_TYPE),
            row("f2", "Kotlin course", "f1", FOLDER_TYPE),
            row("f3", "Kotlin course", null, FOLDER_TYPE),
            row("n1", "Study / Kotlin course / Notes 01", "f2"),
            row("n2", "Study / Kotlin course / Notes 02", "f2"),
            row("n3", "Other", "f2"),
        )
        assertEquals("f2", folderAt(rows, listOf("Study", "Kotlin course")))
        assertNull(folderAt(rows, listOf("Study", "Maths")))
        assertNull(folderAt(rows, emptyList()))
        assertEquals(listOf("Other", "Study / Kotlin course / Notes 01", "Study / Kotlin course / Notes 02"), folderListing(rows, "f2").map { it.title })
        assertEquals(3, nextNumber(rows, "f2", "Study / Kotlin course / Notes"))
        assertEquals(listOf("Study", "Kotlin course"), folderNames(taxonomy, NamePicks("Study", "Kotlin course", "Notes")))
    }

    @Test
    fun presetsFillTheLevelsAndAtLastTakesTheLastPick() {
        val preset = NamePreset("Meeting, last topic", area = "@last", topic = "@last", kind = "Meeting", stamp = "date")
        val picks = applyPreset(preset, NamePicks(area = "Work", topic = "Planning", kind = "Notes"))
        assertEquals(NamePicks("Work", "Planning", "Meeting", "date"), picks)
        assertNull(applyPreset(NamePreset("Scratch", kind = "Scratch"), NamePicks(area = "Work")).area)
    }

    @Test
    fun theScreenFitsBothWays() {
        for (area in listOf(ScreenArea(false, 2, 56, 8, 75), ScreenArea(true, 2, 76, 8, 55))) {
            val layout = NewNotebookLayout(area, taxonomy.listPageSize, taxonomy.presets.size)
            val places = layout.levels + listOf(layout.notebook, layout.folder, layout.presets, layout.contents, layout.recent)
            for (place in places) {
                assertTrue("$place runs past the last row", place.row + 2 + 2 * place.rows - 1 <= area.lastRow)
                assertTrue("$place runs past the last column", place.column + place.width - 1 <= area.lastColumn)
                assertTrue(place.rows >= 1)
            }
            assertEquals(area.lastColumn, layout.createColumn + layout.createWidth - 1)
            assertTrue(layout.notebookTitleRow > layout.nameRow)
        }
    }
}
