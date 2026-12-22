package com.tifunction.xo.muxlauncher.logo

import com.tifunction.xo.muxlauncher.settings.contrast
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

// The checks μx's logo editor runs on every change, ported from its logo guards. A "stop"
// keeps a version from going live until it is fixed; a "warning" asks first. The limits are
// settings (config.yaml launcher.logo_editor.guards), so the owner can change them without a
// new build.

/** The guards' limits, read from config.yaml. */
data class GuardLimits(
    val gapWarn: Double = 5.2,
    val gapStop: Double = 0.5,
    val angleWarn: Double = 15.0,
    val contrastMark: Double = 3.0,
    val contrastMu: Double = 4.5,
)

/**
 * One finding: [key] names its message in text.yaml (logo_editor guard_<key>), [values] fill
 * the message's placeholders. [part] names the part it is about, for the contrast message.
 */
data class GuardFinding(
    val key: String,
    val stop: Boolean,
    val design: DesignKey,
    val values: Map<String, String> = emptyMap(),
)

object LogoGuards {
    /** How far apart the points are that the gap and touch checks measure from, in grid units. */
    private const val STEP = 0.1

    /** The x keeps clear of the tile's edge: inside 7.5 to 56.5. */
    private const val CLEAR_MIN = 7.5
    private const val CLEAR_MAX = 56.5

    /** The micro sign must stay this far from the x. */
    private const val MU_TOUCH = 0.5

    /** Where the micro sign may be at all: a little left of the grid, for its place beside the x. */
    private const val MU_MIN = -4.0
    private const val MU_MAX = 64.0

    /**
     * Every finding for the model. Light and Dark are always checked; One colour only when it
     * is a design of its own, since following Light it has Light's shapes.
     */
    fun check(model: LogoModel, limits: GuardLimits, colours: (DesignKey) -> PaintResolver): List<GuardFinding> {
        val out = mutableListOf<GuardFinding>()
        out += checkDesign(model.light, DesignKey.LIGHT, limits, colours(DesignKey.LIGHT))
        out += checkDesign(model.dark, DesignKey.DARK, limits, colours(DesignKey.DARK))
        if (!model.mono.follow && model.mono.design != null) {
            out += checkDesign(model.mono.design, DesignKey.MONO, limits, colours(DesignKey.MONO))
        }
        return out
    }

    fun checkDesign(design: Design, key: DesignKey, limits: GuardLimits, colours: PaintResolver): List<GuardFinding> {
        val out = mutableListOf<GuardFinding>()
        fun stop(k: String, v: Map<String, String> = emptyMap()) { out += GuardFinding(k, true, key, v) }
        fun warn(k: String, v: Map<String, String> = emptyMap()) { out += GuardFinding(k, false, key, v) }
        val x = design.x
        val parts = listOf(x.through, x.heldA, x.heldB)

        // A part with too few or too many points cannot be measured: report that alone.
        if (parts.any { it.points.size < PartLimits.minPoints(it) || it.points.size > PartLimits.MAX_POINTS }) {
            stop("points")
            return out
        }
        val offGrid = parts.any { p -> p.points.any { it.x !in 0.0..64.0 || it.y !in 0.0..64.0 } }
        val muSamples = if (design.mu.show) sample(muSegs(design.mu), STEP) else emptyList()
        val muPoints = muSamples.flatMap { it.points }
        val muOff = muPoints.any { it.x < MU_MIN || it.x > MU_MAX || it.y < MU_MIN || it.y > MU_MAX }
        if (offGrid || muOff) stop("grid")

        if (!rises(x.through)) {
            stop("rising")
        } else {
            val (low, high) = throughEnds(x.through)!!
            val off = abs(risingAngle(low, high) - 45)
            if (off > limits.angleWarn) warn("angle", mapOf("deg" to one(off)))
        }

        // The gap between the through line and each held line, after their line widths.
        val through = sample(roundedSegs(x.through), 0.5)
        val tHalf = half(x.through)
        val throughFilled = x.through.closed && x.through.fill != null
        var gap = Double.MAX_VALUE
        for (held in listOf(x.heldA, x.heldB)) {
            val hHalf = half(held)
            for (line in sample(roundedSegs(held), STEP)) for (p in line.points) {
                var d = through.minOf { distToPolyline(p, it) } - tHalf - hHalf
                if (throughFilled && insideEvenOdd(p, through)) d = -d
                gap = min(gap, d)
            }
        }
        if (gap <= limits.gapStop) {
            stop("gap")
        } else if (gap < limits.gapWarn - 0.01) {
            warn("gap_warn", mapOf("gap" to one(gap), "limit" to one(limits.gapWarn)))
        }

        // The clear space: the x's outline, line widths included, inside 7.5 to 56.5.
        var lo = Double.MAX_VALUE
        var hi = -Double.MAX_VALUE
        for (part in parts) {
            val h = half(part)
            for (line in sample(roundedSegs(part), STEP)) for (p in line.points) {
                lo = min(lo, min(p.x, p.y) - h)
                hi = max(hi, max(p.x, p.y) + h)
            }
        }
        if (lo < CLEAR_MIN - 0.01 || hi > CLEAR_MAX + 0.01) warn("clear")

        // Contrast of each part and the micro sign against the tile.
        val tile = colours.resolve(design.tile.paint)?.let { (c, a) -> mixOver(c, a, colours.inks.ground) } ?: colours.inks.ground
        for ((name, part) in PART_NAMES.zip(parts)) {
            val paint = (if (part.strokeWidth > 0) part.stroke else null) ?: part.fill
            val (c, a) = colours.resolve(paint) ?: continue
            val ratio = contrast(mixOver(c, a, tile), tile)
            if (ratio < limits.contrastMark) {
                warn("contrast", mapOf("part" to name, "ratio" to one(ratio), "limit" to one(limits.contrastMark)))
            }
        }
        if (design.mu.show) {
            colours.resolve(design.mu.paint)?.let { (c, a) ->
                val ratio = contrast(mixOver(c, a, tile), tile)
                if (ratio < limits.contrastMu) {
                    warn("contrast", mapOf("part" to "mu", "ratio" to one(ratio), "limit" to one(limits.contrastMu)))
                }
            }
        }

        // The micro sign must not touch the x.
        if (muPoints.isNotEmpty()) {
            var near = Double.MAX_VALUE
            for (part in parts) {
                val outline = sample(roundedSegs(part), 0.5)
                val h = half(part)
                val filled = part.closed && part.fill != null
                for (p in muPoints) {
                    var d = outline.minOf { distToPolyline(p, it) } - h
                    if (filled && insideEvenOdd(p, outline)) d = -1.0
                    near = min(near, d)
                }
            }
            if (near - design.mu.thicken / 2 < MU_TOUCH) warn("mu_touch")
        }
        return out
    }

    // Half a part's line width: an open line is always stroked; a closed shape only with a stroke.
    private fun half(part: Part): Double =
        if (part.strokeWidth > 0 && (part.stroke != null || !part.closed)) part.strokeWidth / 2 else 0.0

    /** A number with one decimal, as the messages show it. */
    fun one(n: Double): String = "%.1f".format(java.util.Locale.ROOT, n)
}
