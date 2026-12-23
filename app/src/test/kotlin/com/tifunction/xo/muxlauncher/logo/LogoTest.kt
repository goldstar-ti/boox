package com.tifunction.xo.muxlauncher.logo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

// The logo editor's pure parts: the model and its file, the shapes, the guards, the SVG reader
// and its allow-list, and the export. The joins need Android's path engine and are tried on the
// tablet; only their conic step is checked here.
class LogoTest {

    private val identity = identityModel(muThicken = 1.6)

    // Black on white, as the light header with logo.colour ink draws it.
    private val inkOnPaper = PaintResolver(
        LogoInks(ground = "#FFFFFF", through = "#111111", held = "#111111", mu = "#111111"),
        swatch = { if (it == "carbon_ink") "#111111" else null },
        fixed = { it },
    )

    private fun near(a: Double, b: Double, tol: Double = 0.02) = abs(a - b) <= tol

    private fun sameShape(a: List<Seg>, b: List<Seg>, tol: Double = 0.03): Boolean {
        val pa = sample(a, 0.2).flatMap { it.points }
        val pb = sample(b, 0.2).flatMap { it.points }
        val lb = sample(b, 0.2)
        val la = sample(a, 0.2)
        return pa.all { p -> lb.minOf { distToPolyline(p, it) } <= tol } && pb.all { p -> la.minOf { distToPolyline(p, it) } <= tol }
    }

    @Test
    fun identityDrawsTheHeaderAsBefore() {
        // The arms the header drew before the editor, from ui/logo/MuxLogo.kt.
        val armTop = PathData.parse("M17.43 28.32 L9.76 20.64 A7.7 7.7 0 0 1 20.64 9.76 L28.32 17.43 Z")
        val armBottom = PathData.parse("M35.68 46.57 L43.36 54.24 A7.7 7.7 0 0 0 54.24 43.36 L46.57 35.68 Z")
        // The old arms end in one arc whose chord (15.39) is a little short of its diameter
        // (15.4), so its centre sits 0.32 units off the corner's; the rounded corners draw the
        // true half circle. That is the largest difference, under a pixel in the header.
        assertTrue(sameShape(roundedSegs(identity.light.x.heldA), armTop, 0.35))
        assertTrue(sameShape(roundedSegs(identity.light.x.heldB), armBottom, 0.35))
        assertFalse(sameShape(roundedSegs(identity.light.x.heldA), armBottom, 0.35))
        assertEquals("M15.2 48.8 L48.8 15.2", roundedPathData(identity.light.x.through))
        // The Light micro sign is the header's, unmoved.
        assertTrue(sameShape(muSegs(identity.light.mu), PathData.parse(LogoGlyphs.MU_300), 0.001))
        // And the header's view is the one it always had.
        val (_, view) = headerOps(identity.light, inkOnPaper, showMu = true)
        assertEquals(HEADER_VIEW, view)
    }

    @Test
    fun roundedPathWritesArcsAsMuxDoes() {
        val d = roundedPathData(identity.light.x.heldA)
        assertTrue(d, d.startsWith("M17.43 28.32 L9.76 20.64 A7.7 7.7 0 0 1 9.76 9.76 L9.76 9.76 A7.7 7.7 0 0 1 20.64 9.76"))
        assertTrue(d.endsWith("L28.32 17.43 Z"))
    }

    @Test
    fun modelRoundTripsThroughJson() {
        val (file, id) = LogoFile().duplicate(identity, "Copy")
        val changed = file.makeLive(id)
        val back = decodeLogo(encodeLogo(changed))
        assertEquals(changed, back)
        assertEquals(id, back.live)
        assertEquals(identity, back.liveModel(identityModel(0.0)))
    }

    @Test
    fun versionsKeepTheLiveAndTheIdentityLocked() {
        var (file, a) = LogoFile().duplicate(identity, "A")
        val moved = identity.light.x.movePoint("through", 0, 14.0, 50.0)!!
        file = file.update(a, identity.withDesign(DesignKey.LIGHT, identity.light.copy(x = moved)))
        assertEquals(14.0, file.find(a)!!.model.light.x.through.points[0].x, 0.0)
        file = file.makeLive(a)
        assertTrue(file.locked(a))
        assertEquals(file, file.update(a, identity))
        assertEquals(file, file.delete(a))
        assertTrue(file.locked(IDENTITY_ID))
        file = file.reset()
        assertEquals(IDENTITY_ID, file.live)
        assertTrue(file.delete(a).versions.isEmpty())
        assertEquals("v2", file.duplicate(identity, "B").second)
    }

    @Test
    fun movingPointsKeepsTheRules() {
        val x = identity.light.x
        // A fall is refused: the through line's lower end may not pass its upper end.
        assertNull(x.movePoint("through", 0, 60.0, 48.8))
        // held_b follows held_a while mirrored.
        assertNull(x.movePoint("held_b", 0, 40.0, 40.0))
        val moved = x.movePoint("held_a", 0, 18.0, 29.0)!!
        assertEquals(LogoPoint(46.0, 35.0), moved.heldB.points[0])
        // Points stay on the grid.
        val edge = x.movePoint("held_a", 1, -5.0, 70.0)!!
        assertEquals(0.0, edge.heldA.points[1].x, 0.0)
        assertEquals(64.0, edge.heldA.points[1].y, 0.0)
        // Adding then removing a point gives the part back.
        val (added, at) = x.addPoint("held_a", 0)!!
        assertEquals(5, added.heldA.points.size)
        assertEquals(x, added.removePoint("held_a", at))
        // A line keeps two points.
        assertNull(x.removePoint("through", 0))
    }

    @Test
    fun identityPassesTheGuards() {
        val findings = LogoGuards.checkDesign(identity.light, DesignKey.LIGHT, GuardLimits(), inkOnPaper)
        assertEquals(emptyList<GuardFinding>(), findings)
    }

    @Test
    fun guardsStopABadX() {
        val limits = GuardLimits()
        fun keys(d: Design) = LogoGuards.checkDesign(d, DesignKey.LIGHT, limits, inkOnPaper).map { it.key to it.stop }
        val light = identity.light
        // A falling through line.
        val falling = light.copy(x = light.x.copy(through = light.x.through.copy(points = listOf(LogoPoint(15.2, 15.2), LogoPoint(48.8, 48.8)))))
        assertTrue(("rising" to true) in keys(falling))
        // A held line pushed onto the through line closes the gap.
        val shut = light.copy(x = light.x.copy(through = light.x.through.copy(strokeWidth = 30.0)))
        assertTrue(("gap" to true) in keys(shut))
        // A point off the grid.
        val off = light.copy(x = light.x.copy(through = light.x.through.copy(points = listOf(LogoPoint(15.2, 70.0), LogoPoint(48.8, 15.2)))))
        assertTrue(("grid" to true) in keys(off))
        // A part with one point stops everything else.
        val one = light.copy(x = light.x.copy(through = light.x.through.copy(points = listOf(LogoPoint(15.2, 48.8)))))
        assertEquals(listOf("points" to true), keys(one))
        // A flatter line warns of its angle and a narrower gap.
        val flat = light.copy(x = light.x.copy(through = light.x.through.copy(points = listOf(LogoPoint(15.2, 40.0), LogoPoint(48.8, 24.0)))))
        assertTrue(("angle" to false) in keys(flat))
        // A micro sign moved onto the x.
        val touching = light.copy(mu = light.mu.copy(dx = 8.0, dy = -6.0))
        assertTrue(("mu_touch" to false) in keys(touching))
    }

    @Test
    fun guardsWarnOfLowContrast() {
        val pale = PaintResolver(LogoInks("#FFFFFF", "#EEEEEE", "#111111", "#DDDDDD"), { null }, { it })
        val found = LogoGuards.checkDesign(identity.light, DesignKey.LIGHT, GuardLimits(), pale)
        val contrast = found.filter { it.key == "contrast" }.map { it.values["part"] }
        assertEquals(listOf("through", "mu"), contrast)
        assertFalse(found.any { it.stop })
    }

    @Test
    fun pathDataReadsEveryCommand() {
        val segs = PathData.parse("m10 10 h5 v5 l-5 0 z M0 0 C1 1 2 2 3 3 S5 5 6 6 Q7 7 8 8 T10 10 A2 2 0 0 1 14 10")
        assertEquals(Seg.MoveTo(Pt(10.0, 10.0)), segs[0])
        assertEquals(Seg.LineTo(Pt(15.0, 10.0)), segs[1])
        assertEquals(Seg.LineTo(Pt(15.0, 15.0)), segs[2])
        assertEquals(Seg.LineTo(Pt(10.0, 15.0)), segs[3])
        assertEquals(Seg.Close, segs[4])
        assertEquals(Seg.CubicTo(Pt(4.0, 4.0), Pt(5.0, 5.0), Pt(6.0, 6.0)), segs[7])
        assertEquals(Seg.QuadTo(Pt(9.0, 9.0), Pt(10.0, 10.0)), segs[9])
        val arcEnd = segs.last().end!!
        assertTrue(near(arcEnd.x, 14.0) && near(arcEnd.y, 10.0))
        // A half turn arc reaches 2 units above its chord.
        val top = sample(listOf(Seg.MoveTo(Pt(10.0, 10.0))) + segs.drop(10), 0.1).flatMap { it.points }.minOf { it.y }
        assertTrue(near(top, 8.0, 0.05))
        assertEquals("M10 10 L15 10 L15 15 L10 15 Z", PathData.write(segs.take(5)))
    }

    @Test
    fun transformsCompose() {
        val m = parseTransform("translate(10 0) scale(2)")
        assertEquals(Pt(12.0, 2.0), m.apply(Pt(1.0, 1.0)))
        val back = m.inverse().apply(Pt(12.0, 2.0))
        assertTrue(near(back.x, 1.0) && near(back.y, 1.0))
        assertEquals("matrix(2 0 0 2 10 0)", m.svg())
    }

    @Test
    fun allowListDropsWhatMuxDrops() {
        val text = """
            <?xml version="1.0"?>
            <!DOCTYPE svg [ <!ENTITY big "x"> ]>
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64" onload="alert(1)">
              <script>alert(1)</script>
              <title>Name</title>
              <g style="fill:red" class="a" transform="translate(1 2)">
                <rect x="1.23456" y="2" width="3" height="4" fill="url(http://example.invalid/x)" stroke="url(#ok)" id="r"/>
                <foreignObject><div/></foreignObject>
                <path d="M0 0 L1 1" href="javascript:alert(1)" fill="javascript:x"/>
              </g>
              <image href="x.png"/>
            </svg>
        """.trimIndent()
        val root = Svg.parse(text).single()
        val clean = SvgAllow.clean(root)!!
        val out = Svg.write(listOf(clean))
        assertFalse(out, out.contains("script"))
        assertFalse(out.contains("onload"))
        assertFalse(out.contains("style"))
        assertFalse(out.contains("class"))
        assertFalse(out.contains("foreignObject"))
        assertFalse(out.contains("image"))
        assertFalse(out.contains("javascript"))
        assertFalse(out.contains("http://example"))
        assertTrue(out.contains("stroke=\"url(#ok)\""))
        assertTrue(out.contains("x=\"1.23\""))
        assertTrue(out.contains("<title>Name</title>"))
    }

    @Test
    fun importScalesToTheGrid() {
        val els = Svg.importFile("<svg viewBox=\"0 0 128 64\"><rect x=\"0\" y=\"0\" width=\"128\" height=\"64\" id=\"idle\"/></svg>", 65536)!!
        val box = SvgRender.bounds(els.single())!!
        assertTrue(near(box.x, 0.0) && near(box.w, 64.0) && near(box.y, 16.0) && near(box.h, 32.0))
        // The id nothing refers to is gone.
        assertFalse(Svg.write(els).contains("idle"))
        assertNull(Svg.importFile("<html/>", 65536))
        assertNull(Svg.importFile("<svg viewBox=\"0 0 64 64\"/>", 10))
        assertNull(Svg.importFile("not xml", 65536))
    }

    @Test
    fun exportThenImportKeepsTheBackground() {
        val bg = "<rect x=\"4\" y=\"4\" width=\"56\" height=\"56\" rx=\"12\" fill=\"#5B7A99\" fill-opacity=\"0.25\"/><circle cx=\"32\" cy=\"32\" r=\"10\" fill=\"#111111\"/>"
        val nodes = Svg.parseFragment(bg)
        // The background as stored writes back the same.
        assertEquals(nodes, Svg.parseFragment(Svg.write(nodes)))
        // A file on the 64 grid imports as it was, with nothing wrapped round it.
        val file = "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 64 64\">${Svg.write(nodes)}</svg>"
        assertEquals(nodes, Svg.importFile(file, 65536))
        // The whole logo exported is an SVG the importer accepts.
        val design = identity.light.copy(background = Background(bg, clip = true))
        val exported = exportSvg(design, inkOnPaper)
        assertNotNull(Svg.importFile(exported, 65536))
        assertTrue(exported.contains("clip-path=\"url(#tile)\""))
    }

    @Test
    fun backgroundEditsReturnNewLists() {
        val a = SvgEl("rect", mapOf("x" to "0", "y" to "0", "width" to "10", "height" to "10"))
        val b = SvgEl("circle", mapOf("cx" to "30", "cy" to "30", "r" to "5"))
        val c = SvgEl("ellipse", mapOf("cx" to "50", "cy" to "50", "rx" to "5", "ry" to "3"))
        val nodes = listOf(a, b, c)
        assertEquals(2, BackgroundEdit.hit(nodes, Pt(50.0, 50.0), 0.5))
        assertNull(BackgroundEdit.hit(nodes, Pt(20.0, 50.0), 0.5))
        val (grouped, at) = BackgroundEdit.group(nodes, setOf(0, 1))
        assertEquals(listOf("g", "ellipse"), grouped.map { it.name })
        assertEquals(0, at)
        val (ungrouped, _) = BackgroundEdit.ungroup(grouped, 0)
        assertEquals(nodes, ungrouped)
        val (front, sel) = BackgroundEdit.toFront(nodes, setOf(0))
        assertEquals(listOf(b, c, a), front)
        assertEquals(setOf(2), sel)
        assertEquals(nodes, BackgroundEdit.backward(BackgroundEdit.forward(nodes, setOf(0)).first, setOf(1)).first)
        val moved = BackgroundEdit.moveBy(nodes, setOf(0), 2.0, 3.0)
        assertEquals("translate(2 3)", moved[0].attr("transform"))
        val path = BackgroundEdit.toPath(a)!!
        val dragged = BackgroundEdit.moveNode(path, 1, Pt(12.0, -1.0))
        assertEquals(Pt(12.0, -1.0), BackgroundEdit.nodes(dragged)[1])
    }

    @Test
    fun drawnPathsAreThinned() {
        val wobbly = (0..100).map { Pt(it * 0.5, if (it % 2 == 0) 0.0 else 0.05) }
        assertEquals(2, BackgroundEdit.simplify(wobbly, 0.2).size)
        val el = BackgroundEdit.drawnPath(wobbly, 0.2, mapOf("stroke" to "#111111"))!!
        assertEquals("M0 0 L50 0", el.attr("d"))
    }

    @Test
    fun conicBecomesCubic() {
        val c = conicToCubic(Pt(1.0, 0.0), Pt(1.0, 1.0), Pt(0.0, 1.0), Math.sqrt(0.5))
        assertTrue(near(c.c1.y, 0.5523, 0.001))
        assertTrue(near(c.c2.x, 0.5523, 0.001))
    }

    @Test
    fun monoFollowsLightInOneColour() {
        val mono = identity.design(DesignKey.MONO)
        assertEquals(LogoTokens.THROUGH, mono.x.heldA.fill!!.token)
        assertEquals(LogoTokens.THROUGH, mono.mu.paint.token)
        val own = identity.withDesign(DesignKey.MONO, identity.light)
        assertFalse(own.mono.follow)
    }
}
