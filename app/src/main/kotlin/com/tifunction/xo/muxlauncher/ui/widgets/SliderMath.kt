package com.tifunction.xo.muxlauncher.ui.widgets

import kotlin.math.roundToLong

// The arithmetic of the slider control (SliderControl.kt), kept apart from the drawing so the
// unit tests can check it.

/**
 * [value] moved onto the nearest multiple of [step] from [min], kept between [min] and [max],
 * and rounded to four decimals so a step of 0.05 never shows as 30.050000000000004.
 */
fun snapToStep(value: Double, min: Double, max: Double, step: Double): Double {
    if (value.isNaN()) return min
    val steps = ((value.coerceIn(min, max) - min) / step).roundToLong()
    val snapped = (min + steps * step).coerceIn(min, max)
    return (snapped * 10_000).roundToLong() / 10_000.0
}

/** The value at [fraction] of the way along the slider, snapped. */
fun valueAt(fraction: Float, min: Double, max: Double, step: Double): Double =
    snapToStep(min + fraction.coerceIn(0f, 1f) * (max - min), min, max, step)

/** How far along the slider [value] is, 0 to 1. */
fun fractionOf(value: Double, min: Double, max: Double): Float =
    if (max <= min) 0f else ((value - min) / (max - min)).coerceIn(0.0, 1.0).toFloat()

/** A value as the box shows it: "30" for 30.0, "30.05" for 30.05, with no trailing zeros. */
fun sliderWords(value: Double): String {
    val rounded = (value * 10_000).roundToLong() / 10_000.0
    return if (rounded == rounded.toLong().toDouble()) "${rounded.toLong()}" else rounded.toBigDecimal().stripTrailingZeros().toPlainString()
}

/** A typed value read as a number, with a comma taken as a decimal point. Null when it is not a number. */
fun readTyped(words: String): Double? = words.trim().replace(',', '.').removeSuffix("%").trim().toDoubleOrNull()
