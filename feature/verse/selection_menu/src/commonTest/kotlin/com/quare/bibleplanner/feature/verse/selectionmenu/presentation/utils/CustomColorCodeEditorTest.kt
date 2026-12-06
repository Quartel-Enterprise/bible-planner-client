package com.quare.bibleplanner.feature.verse.selectionmenu.presentation.utils

import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.CustomColorCodeError
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.CustomColorInput
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.CustomColorUiModel
import kotlin.test.Test
import kotlin.test.assertEquals

internal class CustomColorCodeEditorTest {
    private val editor = CustomColorCodeEditor()

    // The picker as it opens: hue 265, lightness 62, set by the sliders.
    private val current = CustomColorUiModel(
        hue = 265,
        saturation = HighlightColor.Custom.DEFAULT_SATURATION,
        lightness = 62,
        code = "#9151EC",
        codeError = null,
        isApplyEnabled = true,
        input = CustomColorInput.SLIDERS,
    )

    @Test
    fun `GIVEN a red hue at middle lightness WHEN the sliders set it THEN shows the hex of the stored colour`() {
        // Given
        val hue = 0
        val lightness = 50

        // When
        val result = editor.fromSliders(
            hue = hue,
            saturation = HighlightColor.Custom.DEFAULT_SATURATION,
            lightness = lightness,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 0,
                saturation = HighlightColor.Custom.DEFAULT_SATURATION,
                lightness = 50,
                code = "#E61A1A",
                codeError = null,
                isApplyEnabled = true,
                input = CustomColorInput.SLIDERS,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN the colour the picker opens with WHEN the sliders set it THEN shows its hex`() {
        // Given
        val hue = 265
        val lightness = 62

        // When
        val result = editor.fromSliders(
            hue = hue,
            saturation = HighlightColor.Custom.DEFAULT_SATURATION,
            lightness = lightness,
        )

        // Then
        assertEquals(
            expected = current,
            actual = result,
        )
    }

    @Test
    fun `GIVEN a green hue WHEN the sliders set it THEN the green channel leads the hex`() {
        // Given
        val hue = 120
        val lightness = 60

        // When
        val result = editor.fromSliders(
            hue = hue,
            saturation = HighlightColor.Custom.DEFAULT_SATURATION,
            lightness = lightness,
        )

        // Then
        assertEquals(
            expected = "#47EB47",
            actual = result.code,
        )
    }

    @Test
    fun `GIVEN a blue hue WHEN the sliders set it THEN the blue channel leads the hex`() {
        // Given
        val hue = 240
        val lightness = 60

        // When
        val result = editor.fromSliders(
            hue = hue,
            saturation = HighlightColor.Custom.DEFAULT_SATURATION,
            lightness = lightness,
        )

        // Then
        assertEquals(
            expected = "#4747EB",
            actual = result.code,
        )
    }

    @Test
    fun `GIVEN a hue between two primaries WHEN the sliders set it THEN mixes the channels in the hex`() {
        // Given
        val hue = 30
        val lightness = 60

        // When
        val result = editor.fromSliders(
            hue = hue,
            saturation = HighlightColor.Custom.DEFAULT_SATURATION,
            lightness = lightness,
        )

        // Then
        assertEquals(
            expected = "#EB9947",
            actual = result.code,
        )
    }

    @Test
    fun `GIVEN a magenta hue WHEN the sliders set it THEN red and blue lead the hex`() {
        // Given
        val hue = 300
        val lightness = 60

        // When
        val result = editor.fromSliders(
            hue = hue,
            saturation = HighlightColor.Custom.DEFAULT_SATURATION,
            lightness = lightness,
        )

        // Then
        assertEquals(
            expected = "#EB47EB",
            actual = result.code,
        )
    }

    @Test
    fun `GIVEN the hue slider at its end WHEN the sliders set it THEN shows the same hex as hue 0`() {
        // Given
        val hue = 360
        val lightness = 60

        // When
        val result = editor.fromSliders(
            hue = hue,
            saturation = HighlightColor.Custom.DEFAULT_SATURATION,
            lightness = lightness,
        )

        // Then
        assertEquals(
            expected = "#EB4747",
            actual = result.code,
        )
    }

    @Test
    fun `GIVEN the darkest lightness WHEN the sliders set it THEN pads the low channels to two digits`() {
        // Given
        val hue = 0
        val lightness = 30

        // When
        val result = editor.fromSliders(
            hue = hue,
            saturation = HighlightColor.Custom.DEFAULT_SATURATION,
            lightness = lightness,
        )

        // Then
        assertEquals(
            expected = "#8A0F0F",
            actual = result.code,
        )
    }

    @Test
    fun `GIVEN the lightest lightness WHEN the sliders set it THEN shows a pale hex`() {
        // Given
        val hue = 0
        val lightness = 85

        // When
        val result = editor.fromSliders(
            hue = hue,
            saturation = HighlightColor.Custom.DEFAULT_SATURATION,
            lightness = lightness,
        )

        // Then
        assertEquals(
            expected = "#F7BABA",
            actual = result.code,
        )
    }

    @Test
    fun `GIVEN a complete hex code WHEN typing it THEN takes its hue - saturation and lightness - and enables apply`() {
        // Given
        val code = "#3A7BD5"

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 215,
                saturation = 65,
                lightness = 53,
                code = "#3A7BD5",
                codeError = null,
                isApplyEnabled = true,
                input = CustomColorInput.CODE,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a lowercase hex code without the hash WHEN typing it THEN reads it as the same colour`() {
        // Given
        val code = "3a7bd5"
        val withHash = editor.fromCode(
            code = "#3A7BD5",
            current = current,
        )

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = withHash.copy(code = "3a7bd5"),
            actual = result,
        )
    }

    @Test
    fun `GIVEN RGB numbers separated by commas WHEN typing them THEN reads the same colour as its hex`() {
        // Given
        val code = "58, 123, 213"
        val fromHex = editor.fromCode(
            code = "#3A7BD5",
            current = current,
        )

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = fromHex.copy(code = "58, 123, 213"),
            actual = result,
        )
    }

    @Test
    fun `GIVEN RGB numbers separated by spaces WHEN typing them THEN reads the same colour as its hex`() {
        // Given
        val code = "58 123 213"
        val fromHex = editor.fromCode(
            code = "#3A7BD5",
            current = current,
        )

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = fromHex.copy(code = "58 123 213"),
            actual = result,
        )
    }

    @Test
    fun `GIVEN RGB numbers wrapped in rgb WHEN typing them THEN reads the same colour as its hex`() {
        // Given
        val code = "rgb(58,123,213)"
        val fromHex = editor.fromCode(
            code = "#3A7BD5",
            current = current,
        )

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = fromHex.copy(code = "rgb(58,123,213)"),
            actual = result,
        )
    }

    @Test
    fun `GIVEN RGB numbers wrapped in rgb with spaces after the commas WHEN typing them THEN reads the colour`() {
        // Given
        val code = "rgb(58, 123, 213)"
        val fromHex = editor.fromCode(
            code = "#3A7BD5",
            current = current,
        )

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = fromHex.copy(code = "rgb(58, 123, 213)"),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a hex code with surrounding spaces WHEN typing it THEN ignores the spaces and keeps the typed text`() {
        // Given
        val code = "  #FF0000  "

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 0,
                saturation = 100,
                lightness = 50,
                code = "  #FF0000  ",
                codeError = null,
                isApplyEnabled = true,
                input = CustomColorInput.CODE,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN RGB numbers with surrounding spaces WHEN typing them THEN ignores the spaces`() {
        // Given
        val code = "  255, 0, 0  "

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 0,
                saturation = 100,
                lightness = 50,
                code = "  255, 0, 0  ",
                codeError = null,
                isApplyEnabled = true,
                input = CustomColorInput.CODE,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN pure red WHEN typing its code THEN the hue is 0`() {
        // Given
        val code = "#FF0000"

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = 0,
            actual = result.hue,
        )
        assertEquals(
            expected = 50,
            actual = result.lightness,
        )
    }

    @Test
    fun `GIVEN pure green WHEN typing its code THEN the hue is 120`() {
        // Given
        val code = "#00FF00"

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = 120,
            actual = result.hue,
        )
    }

    @Test
    fun `GIVEN a red leaning to blue WHEN typing its code THEN the hue wraps to the end of the wheel`() {
        // Given
        val code = "#FF0080"

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = 330,
            actual = result.hue,
        )
    }

    @Test
    fun `GIVEN a too dark colour WHEN typing its code THEN brings the lightness up to 30`() {
        // Given
        val code = "#000080"

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 240,
                saturation = 84,
                lightness = 30,
                code = "#000080",
                codeError = null,
                isApplyEnabled = true,
                input = CustomColorInput.CODE,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a too light colour WHEN typing its code THEN brings the lightness down to 85`() {
        // Given
        val code = "#FFFFCC"

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 60,
                saturation = 67,
                lightness = 85,
                code = "#FFFFCC",
                codeError = null,
                isApplyEnabled = true,
                input = CustomColorInput.CODE,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a grey WHEN typing its code THEN keeps the hue the picker had and takes the lightness of the grey`() {
        // Given
        val code = "#808080"

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 265,
                saturation = 0,
                lightness = 50,
                code = "#808080",
                codeError = null,
                isApplyEnabled = true,
                input = CustomColorInput.CODE,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN white WHEN typing its code THEN keeps the hue and clamps the lightness to 85`() {
        // Given
        val code = "#FFFFFF"

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 265,
                saturation = 0,
                lightness = 85,
                code = "#FFFFFF",
                codeError = null,
                isApplyEnabled = true,
                input = CustomColorInput.CODE,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN black as RGB numbers WHEN typing them THEN keeps the hue and clamps the lightness to 30`() {
        // Given
        val code = "0, 0, 0"

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 265,
                saturation = 0,
                lightness = 30,
                code = "0, 0, 0",
                codeError = null,
                isApplyEnabled = true,
                input = CustomColorInput.CODE,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN an empty field WHEN typing THEN it is unfinished - no error and apply disabled`() {
        // Given
        val code = ""

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = unfinished(code = ""),
            actual = result,
        )
    }

    @Test
    fun `GIVEN the first letters of rgb WHEN typing THEN it is unfinished - no error and apply disabled`() {
        // Given
        val code = "rg"

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = unfinished(code = "rg"),
            actual = result,
        )
    }

    @Test
    fun `GIVEN only the hash WHEN typing THEN it is unfinished - no error and apply disabled`() {
        // Given
        val code = "#"

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = unfinished(code = "#"),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a hex code with three digits WHEN typing THEN it is unfinished and the colour stays as it was`() {
        // Given
        val code = "#3A7"

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = unfinished(code = "#3A7"),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a hex code with five digits WHEN typing THEN it is unfinished`() {
        // Given
        val code = "#3A7BD"

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = unfinished(code = "#3A7BD"),
            actual = result,
        )
    }

    @Test
    fun `GIVEN only two RGB numbers WHEN typing THEN it is unfinished and the colour stays as it was`() {
        // Given
        val code = "58, 123"

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = unfinished(code = "58, 123"),
            actual = result,
        )
    }

    @Test
    fun `GIVEN an rgb wrapper still open WHEN typing THEN it is unfinished`() {
        // Given
        val code = "rgb(58, 123,"

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = unfinished(code = "rgb(58, 123,"),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a code with an error WHEN deleting back to an unfinished code THEN clears the error`() {
        // Given
        val code = "#3A7BD"
        val wrong = editor.fromCode(
            code = "#3A7BDZ",
            current = current,
        )

        // When
        val result = editor.fromCode(
            code = code,
            current = wrong,
        )

        // Then
        assertEquals(
            expected = unfinished(code = "#3A7BD"),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a valid typed code WHEN deleting a digit THEN disables apply and keeps the colour it had reached`() {
        // Given
        val code = "#00008"
        val complete = editor.fromCode(
            code = "#000080",
            current = current,
        )

        // When
        val result = editor.fromCode(
            code = code,
            current = complete,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 240,
                saturation = 84,
                lightness = 30,
                code = "#00008",
                codeError = null,
                isApplyEnabled = false,
                input = CustomColorInput.CODE,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a hex code with a non-hex letter WHEN typing THEN it is not a code and the colour stays as it was`() {
        // Given
        val code = "#3A7BDZ"

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = wrong(
                code = "#3A7BDZ",
                error = CustomColorCodeError.NOT_A_CODE,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a non-hex letter in an unfinished code WHEN typing THEN it is already not a code`() {
        // Given
        val code = "#3G"

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = wrong(
                code = "#3G",
                error = CustomColorCodeError.NOT_A_CODE,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN more than six hex digits WHEN typing THEN it is not a code`() {
        // Given
        val code = "#3A7BD5F"

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = wrong(
                code = "#3A7BD5F",
                error = CustomColorCodeError.NOT_A_CODE,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN more than three RGB numbers WHEN typing THEN it is not a code`() {
        // Given
        val code = "58, 123, 213, 4"

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = wrong(
                code = "58, 123, 213, 4",
                error = CustomColorCodeError.NOT_A_CODE,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN letters among RGB numbers WHEN typing THEN it is not a code`() {
        // Given
        val code = "58, abc, 213"

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = wrong(
                code = "58, abc, 213",
                error = CustomColorCodeError.NOT_A_CODE,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN an RGB value above 255 WHEN typing THEN it is out of range and the colour stays as it was`() {
        // Given
        val code = "300, 10, 10"

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = wrong(
                code = "300, 10, 10",
                error = CustomColorCodeError.RGB_OUT_OF_RANGE,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN an RGB value above 255 before the third number WHEN typing THEN it is already out of range`() {
        // Given
        val code = "300, 10"

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = wrong(
                code = "300, 10",
                error = CustomColorCodeError.RGB_OUT_OF_RANGE,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN an RGB value of 256 inside rgb WHEN typing THEN it is out of range`() {
        // Given
        val code = "rgb(10, 256, 10)"

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = wrong(
                code = "rgb(10, 256, 10)",
                error = CustomColorCodeError.RGB_OUT_OF_RANGE,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN an RGB value with four digits WHEN typing THEN it is out of range`() {
        // Given
        val code = "1000, 10, 10"

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = wrong(
                code = "1000, 10, 10",
                error = CustomColorCodeError.RGB_OUT_OF_RANGE,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN RGB values of exactly 255 WHEN typing THEN accepts them`() {
        // Given
        val code = "255, 255, 0"

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 60,
                saturation = 100,
                lightness = 50,
                code = "255, 255, 0",
                codeError = null,
                isApplyEnabled = true,
                input = CustomColorInput.CODE,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a typed code with an error WHEN a slider moves THEN shows the hex of the stored colour without error`() {
        // Given
        val wrong = editor.fromCode(
            code = "#3A7BDZ",
            current = current,
        )

        // When
        val result = editor.fromSliders(
            hue = wrong.hue,
            saturation = HighlightColor.Custom.DEFAULT_SATURATION,
            lightness = 70,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 265,
                saturation = HighlightColor.Custom.DEFAULT_SATURATION,
                lightness = 70,
                code = "#A875F0",
                codeError = null,
                isApplyEnabled = true,
                input = CustomColorInput.SLIDERS,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN full saturation at middle lightness WHEN the square sets it THEN shows the pure colour of the hue`() {
        // Given
        val hue = 0
        val saturation = 100
        val lightness = 50

        // When
        val result = editor.fromSliders(
            hue = hue,
            saturation = saturation,
            lightness = lightness,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 0,
                saturation = 100,
                lightness = 50,
                code = "#FF0000",
                codeError = null,
                isApplyEnabled = true,
                input = CustomColorInput.SLIDERS,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN no saturation at middle lightness WHEN the square sets it THEN shows a grey and keeps the hue`() {
        // Given
        val hue = 200
        val saturation = 0
        val lightness = 50

        // When
        val result = editor.fromSliders(
            hue = hue,
            saturation = saturation,
            lightness = lightness,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 200,
                saturation = 0,
                lightness = 50,
                code = "#808080",
                codeError = null,
                isApplyEnabled = true,
                input = CustomColorInput.SLIDERS,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN no saturation at another hue WHEN the square sets it THEN shows the same grey`() {
        // Given
        val hue = 30
        val saturation = 0
        val lightness = 50

        // When
        val result = editor.fromSliders(
            hue = hue,
            saturation = saturation,
            lightness = lightness,
        )

        // Then
        assertEquals(
            expected = "#808080",
            actual = result.code,
        )
    }

    @Test
    fun `GIVEN half saturation WHEN the square sets it THEN shows the muted colour of the hue`() {
        // Given
        val hue = 120
        val saturation = 50
        val lightness = 50

        // When
        val result = editor.fromSliders(
            hue = hue,
            saturation = saturation,
            lightness = lightness,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 120,
                saturation = 50,
                lightness = 50,
                code = "#40BF40",
                codeError = null,
                isApplyEnabled = true,
                input = CustomColorInput.SLIDERS,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN full saturation at the lightest lightness WHEN the square sets it THEN keeps both limits as they are`() {
        // Given
        val hue = 240
        val saturation = HighlightColor.Custom.MAX_SATURATION
        val lightness = HighlightColor.Custom.MAX_LIGHTNESS

        // When
        val result = editor.fromSliders(
            hue = hue,
            saturation = saturation,
            lightness = lightness,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 240,
                saturation = 100,
                lightness = 85,
                code = "#B3B3FF",
                codeError = null,
                isApplyEnabled = true,
                input = CustomColorInput.SLIDERS,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN no saturation at the darkest lightness WHEN the square sets it THEN keeps both limits as they are`() {
        // Given
        val hue = 240
        val saturation = HighlightColor.Custom.MIN_SATURATION
        val lightness = HighlightColor.Custom.MIN_LIGHTNESS

        // When
        val result = editor.fromSliders(
            hue = hue,
            saturation = saturation,
            lightness = lightness,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 240,
                saturation = 0,
                lightness = 30,
                code = "#4D4D4D",
                codeError = null,
                isApplyEnabled = true,
                input = CustomColorInput.SLIDERS,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a drag past the vivid edge of the square WHEN it reports the colour THEN stops at full saturation`() {
        // Given
        val hue = 0
        val saturation = 150
        val lightness = 50

        // When
        val result = editor.fromSliders(
            hue = hue,
            saturation = saturation,
            lightness = lightness,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 0,
                saturation = 100,
                lightness = 50,
                code = "#FF0000",
                codeError = null,
                isApplyEnabled = true,
                input = CustomColorInput.SLIDERS,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a drag past the grey edge of the square WHEN it reports the colour THEN stops at no saturation`() {
        // Given
        val hue = 200
        val saturation = -20
        val lightness = 50

        // When
        val result = editor.fromSliders(
            hue = hue,
            saturation = saturation,
            lightness = lightness,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 200,
                saturation = 0,
                lightness = 50,
                code = "#808080",
                codeError = null,
                isApplyEnabled = true,
                input = CustomColorInput.SLIDERS,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a drag past the dark edge of the square WHEN it reports the colour THEN stops at lightness 30`() {
        // Given
        val hue = 0
        val saturation = 100
        val lightness = 10

        // When
        val result = editor.fromSliders(
            hue = hue,
            saturation = saturation,
            lightness = lightness,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 0,
                saturation = 100,
                lightness = 30,
                code = "#990000",
                codeError = null,
                isApplyEnabled = true,
                input = CustomColorInput.SLIDERS,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a drag past the light edge of the square WHEN it reports the colour THEN stops at lightness 85`() {
        // Given
        val hue = 0
        val saturation = 100
        val lightness = 100

        // When
        val result = editor.fromSliders(
            hue = hue,
            saturation = saturation,
            lightness = lightness,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 0,
                saturation = 100,
                lightness = 85,
                code = "#FFB3B3",
                codeError = null,
                isApplyEnabled = true,
                input = CustomColorInput.SLIDERS,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a drag past the end of the hue bar WHEN it reports the colour THEN stops at the end of the bar`() {
        // Given
        val hue = 400
        val saturation = 100
        val lightness = 50

        // When
        val result = editor.fromSliders(
            hue = hue,
            saturation = saturation,
            lightness = lightness,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 360,
                saturation = 100,
                lightness = 50,
                code = "#FF0000",
                codeError = null,
                isApplyEnabled = true,
                input = CustomColorInput.SLIDERS,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a drag before the start of the hue bar WHEN it reports the colour THEN stops at the start of the bar`() {
        // Given
        val hue = -10
        val saturation = 100
        val lightness = 50

        // When
        val result = editor.fromSliders(
            hue = hue,
            saturation = saturation,
            lightness = lightness,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 0,
                saturation = 100,
                lightness = 50,
                code = "#FF0000",
                codeError = null,
                isApplyEnabled = true,
                input = CustomColorInput.SLIDERS,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a drag outside every range WHEN it reports the colour THEN shows the hex of the clamped colour`() {
        // Given
        val hue = 500
        val saturation = -5
        val lightness = 120

        // When
        val result = editor.fromSliders(
            hue = hue,
            saturation = saturation,
            lightness = lightness,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 360,
                saturation = 0,
                lightness = 85,
                code = "#D9D9D9",
                codeError = null,
                isApplyEnabled = true,
                input = CustomColorInput.SLIDERS,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN an almost white colour WHEN typing its code THEN keeps it pale instead of vivid`() {
        // Given
        val code = "#FEFEFF"

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 240,
                saturation = 1,
                lightness = 85,
                code = "#FEFEFF",
                codeError = null,
                isApplyEnabled = true,
                input = CustomColorInput.CODE,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a too dark muted colour WHEN typing its code THEN keeps its chroma at the clamped lightness`() {
        // Given
        val code = "#1A0D0D"

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 0,
                saturation = 8,
                lightness = 30,
                code = "#1A0D0D",
                codeError = null,
                isApplyEnabled = true,
                input = CustomColorInput.CODE,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a too light muted colour WHEN typing its code THEN keeps its chroma at the clamped lightness`() {
        // Given
        val code = "242, 230, 230"

        // When
        val result = editor.fromCode(
            code = code,
            current = current,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 0,
                saturation = 16,
                lightness = 85,
                code = "242, 230, 230",
                codeError = null,
                isApplyEnabled = true,
                input = CustomColorInput.CODE,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a picker moved to another hue WHEN typing a grey THEN keeps that hue and drops the saturation`() {
        // Given
        val code = "#808080"
        val moved = editor.fromSliders(
            hue = 120,
            saturation = 35,
            lightness = 70,
        )

        // When
        val result = editor.fromCode(
            code = code,
            current = moved,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 120,
                saturation = 0,
                lightness = 50,
                code = "#808080",
                codeError = null,
                isApplyEnabled = true,
                input = CustomColorInput.CODE,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a picker at another saturation WHEN typing an unfinished code THEN the colour stays as it was`() {
        // Given
        val code = "#3A7"
        val moved = editor.fromSliders(
            hue = 120,
            saturation = 35,
            lightness = 70,
        )

        // When
        val result = editor.fromCode(
            code = code,
            current = moved,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 120,
                saturation = 35,
                lightness = 70,
                code = "#3A7",
                codeError = null,
                isApplyEnabled = false,
                input = CustomColorInput.CODE,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a picker at another saturation WHEN typing a wrong code THEN the colour stays as it was`() {
        // Given
        val code = "300, 0, 0"
        val moved = editor.fromSliders(
            hue = 120,
            saturation = 35,
            lightness = 70,
        )

        // When
        val result = editor.fromCode(
            code = code,
            current = moved,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 120,
                saturation = 35,
                lightness = 70,
                code = "300, 0, 0",
                codeError = CustomColorCodeError.RGB_OUT_OF_RANGE,
                isApplyEnabled = false,
                input = CustomColorInput.CODE,
            ),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a valid typed code WHEN the square moves to another saturation THEN the code follows the square`() {
        // Given
        val typed = editor.fromCode(
            code = "#3A7BD5",
            current = current,
        )

        // When
        val result = editor.fromSliders(
            hue = typed.hue,
            saturation = 50,
            lightness = 50,
        )

        // Then
        assertEquals(
            expected = CustomColorUiModel(
                hue = 215,
                saturation = 50,
                lightness = 50,
                code = "#4075BF",
                codeError = null,
                isApplyEnabled = true,
                input = CustomColorInput.SLIDERS,
            ),
            actual = result,
        )
    }

    private fun unfinished(code: String): CustomColorUiModel = current.copy(
        code = code,
        codeError = null,
        isApplyEnabled = false,
        input = CustomColorInput.CODE,
    )

    private fun wrong(
        code: String,
        error: CustomColorCodeError,
    ): CustomColorUiModel = current.copy(
        code = code,
        codeError = error,
        isApplyEnabled = false,
        input = CustomColorInput.CODE,
    )
}
