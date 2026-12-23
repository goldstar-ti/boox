package com.tifunction.xo.muxlauncher.settings

import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class PaletteTest {

    // A few swatches from config.yaml, enough to try each rule.
    private val colours = ColoursConfig(
        tintGreys = false,
        ink = "carbon_ink",
        paper = "canvas_white",
        greys = mapOf("canvas_white" to "#FFFFFF", "paper_tint" to "#EAEFF4", "carbon_ink" to "#14191F"),
        accents = mapOf("fjord_blue" to "#4E7A9E", "sunlit_wash" to "#EFE4C8"),
    )

    @Test
    fun lightnessMatchesTheColourSystem() {
        // The colour system gives each grey's lightness as a whole number. Three of them:
        assertEquals(100, lightness("#FFFFFF").roundToInt())
        assertEquals(94, lightness("#EAEFF4").roundToInt())
        assertEquals(9, lightness("#14191F").roundToInt())
        assertEquals(0, lightness("#000000").roundToInt())
    }

    @Test
    fun aNeutralGreyLooksAsLight() {
        assertEquals("#FFFFFF", neutralGrey("#FFFFFF"))
        assertEquals("#000000", neutralGrey("#000000"))
        assertEquals("#EEEEEE", neutralGrey("#EAEFF4"))
        assertEquals("#191919", neutralGrey("#14191F"))
        assertEquals("#767676", neutralGrey("#4E7A9E"))
        for (hex in listOf("#EAEFF4", "#14191F", "#4E7A9E", "#C49A45")) {
            assertEquals(lightness(hex), lightness(neutralGrey(hex)), 0.5)
        }
    }

    @Test
    fun greysAreNeutralUnlessTinted() {
        assertEquals("#EEEEEE", Palette(colours, "accent_only").hex("paper_tint"))
        assertEquals("#EAEFF4", Palette(colours.copy(tintGreys = true), "accent_only").hex("paper_tint"))
        // With no colour on the panel the tint goes, whatever tint_greys says.
        assertEquals("#EEEEEE", Palette(colours.copy(tintGreys = true), "none").hex("paper_tint"))
    }

    @Test
    fun accentsShowWhereColourIsAllowed() {
        assertEquals("#4E7A9E", Palette(colours, "accent_only").hex("fjord_blue"))
        assertEquals("#4E7A9E", Palette(colours, "icons").hex("fjord_blue"))
        assertEquals("#767676", Palette(colours, "none").hex("fjord_blue"))
    }

    @Test
    fun aFixedColourGoesGreyOnlyWithoutColour() {
        // The logo's identity colours are not swatches, but eink.colour none still greys them.
        assertEquals("#0254B5", Palette(colours, "accent_only").fixed("#0254B5"))
        assertEquals(neutralGrey("#0254B5"), Palette(colours, "none").fixed("#0254B5"))
    }

    @Test
    fun textOnAFillIsWhicheverStandsOutMore() {
        val palette = Palette(colours, "accent_only")
        assertEquals("#FFFFFF", palette.textOn("carbon_ink"))
        assertEquals("#FFFFFF", palette.textOn("fjord_blue"))
        // A light accent gets the ink.
        assertEquals("#191919", palette.textOn("sunlit_wash"))
    }

    @Test
    fun aNameThatIsNotASwatchIsAnError() {
        try {
            Palette(colours, "accent_only").hex("carbon_inc")
            fail("a name that is not a swatch should throw")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message!!.contains("carbon_inc"))
        }
    }

    @Test
    fun contrastRunsFromOneToTwentyOne() {
        assertEquals(21.0, contrast("#000000", "#FFFFFF"), 0.01)
        assertEquals(1.0, contrast("#4E7A9E", "#4E7A9E"), 0.01)
    }
}
