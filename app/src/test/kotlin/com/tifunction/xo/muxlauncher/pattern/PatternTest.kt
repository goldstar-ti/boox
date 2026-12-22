package com.tifunction.xo.muxlauncher.pattern

import com.tifunction.xo.muxlauncher.dashboard.Dashboard
import com.tifunction.xo.muxlauncher.dashboard.DashboardSet
import com.tifunction.xo.muxlauncher.dashboard.PatternChoice
import com.tifunction.xo.muxlauncher.dashboard.Placement
import com.tifunction.xo.muxlauncher.dashboard.StyleChoice
import com.tifunction.xo.muxlauncher.dashboard.decodeDashboards
import com.tifunction.xo.muxlauncher.dashboard.encodeDashboards
import com.tifunction.xo.muxlauncher.settings.Settings
import com.tifunction.xo.muxlauncher.settings.SettingsParser
import com.tifunction.xo.muxlauncher.settings.patternAngles
import com.tifunction.xo.muxlauncher.settings.patternKinds
import java.io.File
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class PatternTest {

    private fun read(name: String) = File("../design/launcher/yaml", name).readText()

    private val settings: Settings by lazy {
        SettingsParser.parse(read("text.yaml"), read("config.yaml"), read("type.yaml"), read("taxonomy.yaml"))
    }

    // Every kind, and the lines kind in every direction, at one cell and at two.
    private val tiles: List<Pair<String, PatternTile>> by lazy {
        buildList {
            for (pitch in listOf(31f, 62f)) {
                for (kind in patternKinds) {
                    val angles = if (kind == "lines") patternAngles else listOf("horizontal")
                    for (angle in angles) add("$kind $angle at $pitch" to patternTile(kind, pitch, linePx = 2f, dotPx = 6f, angle = angle))
                }
            }
        }
    }

    @Test
    fun everyKindHasShapesAndEachReachesIntoItsTile() {
        for ((name, tile) in tiles) {
            assertTrue("$name: tile is ${tile.width} by ${tile.height}", tile.width >= 1 && tile.height >= 1)
            assertTrue("$name has no shapes", tile.shapes.isNotEmpty())
            for (shape in tile.shapes) {
                assertTrue("$name: $shape lies outside its tile", shape.bounds.overlapsTile(tile.width.toFloat(), tile.height.toFloat()))
            }
        }
    }

    // A shape cut by the right or the bottom edge must be finished from the left or the top, or
    // the tiles would show a seam where they meet.
    @Test
    fun aShapeCutByAnEdgeIsFinishedFromTheFarEdge() {
        for ((name, tile) in tiles) {
            val w = tile.width.toFloat()
            val h = tile.height.toFloat()
            for (shape in tile.shapes) {
                if (shape.bounds.right > w) {
                    assertTrue("$name: $shape runs off the right with no copy at the left", tile.shapes.any { near(it, shape.moved(-w, 0f)) })
                }
                if (shape.bounds.bottom > h) {
                    assertTrue("$name: $shape runs off the bottom with no copy at the top", tile.shapes.any { near(it, shape.moved(0f, -h)) })
                }
            }
        }
    }

    @Test
    fun everyLineIsAtLeastTwoPixels() {
        for ((name, tile) in tiles) {
            for (shape in tile.shapes) {
                when (shape) {
                    is PatternShape.Line -> assertTrue(name, shape.widthPx >= 2f)
                    is PatternShape.Curve -> assertTrue(name, shape.widthPx >= 2f)
                    is PatternShape.Dot -> assertTrue(name, shape.radius * 2 >= 2f)
                    is PatternShape.Fill -> {}
                }
            }
        }
    }

    // The repeat of each kind, from GeoPattern's lattice, at one cell (31 pixels) from one sign or line to the next.
    @Test
    fun tilesAreGeoPatternsRepeatRoundedToWholePixels() {
        fun size(kind: String, angle: String = "horizontal") = patternTile(kind, 31f, 2f, 6f, angle).let { it.width to it.height }
        assertEquals(31 to 31, size("squares"))
        // Two triangles across, two rows of triangles 31 x sqrt(3) / 2 tall down.
        assertEquals(31 to 54, size("triangles"))
        // Sides of 2/3 x 31: two columns 1.5 sides apart across, one hexagon (side x sqrt(3)) down.
        assertEquals(62 to 36, size("hexagons"))
        assertEquals(31 to 31, size("diamonds"))
        // Rows of chevrons 0.66 of their height apart.
        assertEquals(31 to 20, size("chevrons"))
        // One sign across (two squares of 15.5), two rows down.
        assertEquals(31 to 62, size("plusSigns"))
        // Two columns of crosses across, one cross down.
        assertEquals(62 to 31, size("xes"))
        // One period (8 gaps) across, one gap down.
        assertEquals(248 to 31, size("sineWaves"))
        assertEquals(31 to 31, size("lines"))
        // A diagonal tile is the pitch x sqrt(2) on each side, so the lines are 31 apart measured across them.
        assertEquals(44 to 44, size("lines", "rising"))
        assertEquals(31 to 31, size("dots"))
    }

    // GeoPattern's plus signs and crosses overlap; drawn at SIGN_SIZE they must stand apart.
    @Test
    fun plusSignsAndCrossesStandApart() {
        for (kind in listOf("plusSigns", "xes")) {
            for (pitch in listOf(31f, 62f, 93f)) {
                val tile = patternTile(kind, pitch, 2f, 6f)
                // Each sign is two rectangles about one centre. Its reach is the farthest corner from it.
                val signs = signCentres(tile.shapes.filterIsInstance<PatternShape.Fill>())
                assertTrue(kind, signs.size >= 2)
                val reach = tile.shapes.filterIsInstance<PatternShape.Fill>().first().let { arm ->
                    val (cx, cy) = centre(arm.points)
                    arm.points.maxOf { hypot(it.x - cx, it.y - cy) }
                }
                // Copies one tile away on every side, so neighbours across an edge are counted too.
                val centres = distinct(
                    signs.flatMap { (x, y) ->
                        listOf(-1, 0, 1).flatMap { i -> listOf(-1, 0, 1).map { j -> (x + i * tile.width) to (y + j * tile.height) } }
                    },
                )
                for (a in centres.indices) {
                    for (b in a + 1 until centres.size) {
                        val apart = hypot(centres[a].first - centres[b].first, centres[a].second - centres[b].second)
                        assertTrue("$kind at $pitch: two signs $apart apart, each reaching $reach", apart > reach * 2)
                    }
                }
            }
        }
    }

    @Test
    fun anUnknownKindDrawsNothing() {
        assertTrue(patternTile("tessellation", 31f, 2f, 6f).shapes.isEmpty())
        assertNull(patternLook(PatternChoice(kind = "tessellation"), settings, 31, underText = false, onInk = false))
        assertNull(patternLook(PatternChoice(), settings, 31, underText = false, onInk = false))
    }

    @Test
    fun aLookTakesTheDefaultsAndKeepsWordsReadable() {
        val config = settings.launcher.patterns
        val plain = patternLook(PatternChoice(kind = "dots"), settings, 31, underText = false, onInk = false)!!
        assertEquals(settings.palette.hex(config.colour), plain.colour)
        assertEquals(config.strength.toFloat(), plain.strength)
        assertEquals((config.scale * 31).toFloat(), plain.pitchPx)
        assertEquals(config.angle, plain.angle)
        // On a black strip the default colour is the lighter one.
        val onInk = patternLook(PatternChoice(kind = "dots"), settings, 31, underText = true, onInk = true)!!
        assertEquals(settings.palette.hex(config.colourOnInk), onInk.colour)
        // Behind words the strength never passes text_cap; with nothing over it, it may.
        val strong = PatternChoice(kind = "squares", strength = 1.0)
        assertEquals(config.textCap.toFloat(), patternLook(strong, settings, 31, underText = true, onInk = false)!!.strength)
        assertEquals(1f, patternLook(strong, settings, 31, underText = false, onInk = false)!!.strength)
        // A colour that is not a swatch (a typo, or a swatch since taken out) falls back to the default.
        val typo = patternLook(PatternChoice(kind = "dots", colour = "carbon_inc"), settings, 31, underText = false, onInk = false)!!
        assertEquals(settings.palette.hex(config.colour), typo.colour)
    }

    @Test
    fun patternsSurviveTheJsonFileAndOlderFilesStillLoad() {
        val pattern = PatternChoice(kind = "hexagons", colour = "fjord_blue", strength = 0.2, scale = 3.0)
        val set = DashboardSet(
            listOf(
                Dashboard(
                    id = "board",
                    name = "Patterns",
                    background = PatternChoice(kind = "lines", angle = "rising"),
                    portrait = listOf(
                        Placement(
                            id = "a", widget = "mux_list", column = 1, row = 1, width = 10, height = 6,
                            style = StyleChoice(backdrop = pattern, headerPattern = PatternChoice(kind = "dots")),
                        ),
                    ),
                ),
            ),
        )
        assertEquals(set, decodeDashboards(encodeDashboards(set)))

        // A file written before patterns: no background, backdrop or headerPattern keys.
        val older = """{"dashboards": [{"id": "home", "name": "Home", "portrait": [{"id": "a", "widget": "day", "column": 1, "row": 1, "width": 8, "height": 4, "style": {"header": "open"}}]}]}"""
        val loaded = decodeDashboards(older).dashboards.single()
        assertEquals(PatternChoice(), loaded.background)
        assertEquals(PatternChoice(), loaded.portrait.single().style.backdrop)
        assertEquals("open", loaded.portrait.single().style.header)

        // A pattern left at none is not written, so the file stays as short as before.
        val plain = encodeDashboards(DashboardSet(listOf(Dashboard(id = "x", name = "X"))))
        assertFalse(plain.contains("background"))
    }

    @Test
    fun theShippedPatternSettingsOfferEveryKind() {
        val config = settings.launcher.patterns
        assertEquals(patternKinds.toSet(), config.kinds.toSet())
        assertTrue(config.strengths.any { it <= config.textCap })
        assertTrue(config.linePx >= 2)
    }

    @Test
    fun aPatternTheLauncherCannotDrawIsAnError() {
        val original = read("config.yaml")
        val withTypo = original.replace("\"plusSigns\", \"xes\"", "\"plusSigns\", \"tessellation\"")
        assertTrue("the test's replace found nothing to change", withTypo != original)
        try {
            SettingsParser.parse(read("text.yaml"), withTypo, read("type.yaml"), read("taxonomy.yaml"))
            fail("a kind the launcher cannot draw should throw")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message!!.contains("launcher.patterns.kinds"))
        }
    }

    @Test
    fun aDefaultStrengthThatIsNotAStepIsAnError() {
        val original = read("config.yaml")
        val withTypo = original.replace("    strength: 0.3\n", "    strength: 0.35\n")
        assertTrue("the test's replace found nothing to change", withTypo != original)
        try {
            SettingsParser.parse(read("text.yaml"), withTypo, read("type.yaml"), read("taxonomy.yaml"))
            fail("a strength the panel does not offer should throw")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message!!.contains("launcher.patterns.strength"))
        }
    }

    // Two shapes of the same kind whose points are all within a hundredth of a pixel.
    private fun near(a: PatternShape, b: PatternShape): Boolean {
        val pa = points(a)
        val pb = points(b)
        return a::class == b::class && pa.size == pb.size && pa.zip(pb).all { (p, q) -> abs(p.x - q.x) < 0.01f && abs(p.y - q.y) < 0.01f }
    }

    private fun points(shape: PatternShape): List<Point> = when (shape) {
        is PatternShape.Fill -> shape.points
        is PatternShape.Line -> shape.points
        is PatternShape.Dot -> listOf(shape.centre)
        is PatternShape.Curve -> listOf(shape.start) + shape.curves.flatMap { listOf(it.first, it.second, it.third) }
    }

    // The centre of a rectangle.
    private fun centre(points: List<Point>): Pair<Float, Float> =
        (points.sumOf { it.x.toDouble() } / points.size).toFloat() to (points.sumOf { it.y.toDouble() } / points.size).toFloat()

    // The centres of the signs: the two arms of one sign share a centre, within half a pixel.
    private fun signCentres(arms: List<PatternShape.Fill>): List<Pair<Float, Float>> = distinct(arms.map { centre(it.points) })

    // The points with any that lie within half a pixel of one already kept left out.
    private fun distinct(points: List<Pair<Float, Float>>): List<Pair<Float, Float>> {
        val kept = mutableListOf<Pair<Float, Float>>()
        for (p in points) if (kept.none { hypot(it.first - p.first, it.second - p.second) < 0.5f }) kept.add(p)
        return kept
    }

    @Test
    fun aDiagonalTileKeepsItsLinesAtAnEighthOfATurn() {
        // Rounded to whole pixels, a diagonal tile stays square, so its lines stay at 45 degrees.
        for (pitch in listOf(31f, 62f, 93f, 124f, 186f)) {
            val tile = patternTile("lines", pitch, 2f, 6f, "rising")
            assertEquals(tile.width, tile.height)
            assertTrue(abs(tile.width - pitch * sqrt(2f)) <= 0.5f)
        }
    }
}
