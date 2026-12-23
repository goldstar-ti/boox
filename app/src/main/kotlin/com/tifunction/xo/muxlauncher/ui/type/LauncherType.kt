package com.tifunction.xo.muxlauncher.ui.type

import android.content.res.AssetManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import com.tifunction.xo.muxlauncher.settings.TypeConfig
import com.tifunction.xo.muxlauncher.settings.TypeRole

/**
 * Turns the nine roles in type.yaml into Compose text styles.
 *
 * Roboto Flex is one font file with thirteen axes. A role is a set of axis values, so each
 * role gets its own Font, made from the same file with that role's variation settings.
 *
 * Sizes in type.yaml are dp, as on the design boards. They are converted with the same
 * density as everything else, so the system font scale (0.7 on this tablet) does not
 * shrink them. Text size is changed by text_scale in the YAML instead.
 */
class LauncherType(
    private val config: TypeConfig,
    private val assets: AssetManager,
    private val density: Density,
    // config.yaml's size.text_scale. It multiplies type.yaml's own text_scale.
    private val extraTextScale: Double,
) {
    // One TextStyle per role and override, built once.
    private val cache = HashMap<String, TextStyle>()

    /**
     * The style for [role]. The other values override that role's size, wght, tracking (em)
     * or line height (a multiple of the size) for one use, such as the large header clock.
     */
    fun style(
        role: String,
        sizeDp: Double? = null,
        weight: Double? = null,
        trackingEm: Double? = null,
        lineHeight: Double? = null,
    ): TextStyle =
        cache.getOrPut("$role/$sizeDp/$weight/$trackingEm/$lineHeight") {
            build(role, sizeDp, weight, trackingEm, lineHeight)
        }

    fun caps(role: String): Boolean = roleOf(role).caps

    private fun roleOf(role: String): TypeRole =
        config.roles[role] ?: error("type.yaml has no role called $role")

    private fun build(
        roleName: String,
        sizeOverride: Double?,
        weightOverride: Double?,
        trackingOverride: Double?,
        lineHeightOverride: Double?,
    ): TextStyle {
        val role = roleOf(roleName)
        val sizeDp = sizeOverride ?: role.size
        val scale = config.textScale * extraTextScale

        // A role lists only the axes it changes. The rest come from the defaults.
        val values = HashMap<String, Float>()
        for ((tag, raw) in config.defaults) values[tag] = axisValue(tag, raw, sizeDp)
        for ((tag, raw) in role.axes) values[tag] = axisValue(tag, raw, sizeDp)
        weightOverride?.let { values["wght"] = it.toFloat() }
        values["GRAD"] = (values["GRAD"] ?: 0f) + config.gradeOffset

        val settings = FontVariation.Settings(
            *values.map { (tag, value) -> FontVariation.Setting(tag, value) }.toTypedArray(),
        )
        val weight = FontWeight((values["wght"] ?: 400f).toInt())
        val font = Font(
            path = config.fontFile,
            assetManager = assets,
            weight = weight,
            variationSettings = settings,
        )

        return TextStyle(
            fontFamily = FontFamily(font),
            fontWeight = weight,
            fontSize = sp(sizeDp * scale),
            lineHeight = sp(sizeDp * scale * (lineHeightOverride ?: role.lineHeight)),
            letterSpacing = (trackingOverride ?: role.tracking).em,
            fontFeatureSettings = if (config.figures == "tabular") "tnum" else null,
        )
    }

    // "auto" for the optical size means: follow the text size, as the web boards do.
    private fun axisValue(tag: String, raw: String, sizeDp: Double): Float {
        if (raw == "auto") {
            val range = config.axes[tag]
            val size = sizeDp.toFloat()
            return if (range == null) size else size.coerceIn(range.min.toFloat(), range.max.toFloat())
        }
        return raw.toFloat()
    }

    // dp to sp at this density: the result draws exactly that many dp, whatever the font scale is.
    private fun sp(dp: Double): TextUnit = with(density) { androidx.compose.ui.unit.Dp(dp.toFloat()).toSp() }
}
