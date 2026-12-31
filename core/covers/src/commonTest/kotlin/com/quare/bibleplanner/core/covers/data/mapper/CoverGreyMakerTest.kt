package com.quare.bibleplanner.core.covers.data.mapper

import com.quare.bibleplanner.core.covers.fixture.greyLottieJson
import com.quare.bibleplanner.core.covers.fixture.lottieJson
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals

internal class CoverGreyMakerTest {
    private val greyMaker = CoverGreyMaker()

    @Test
    fun `GIVEN still and animated colors WHEN making the grey copy THEN only the colors change to their luminance`() {
        // Given
        val lottie = lottieJson("ruth")

        // When
        val grey = createGrey(lottie)

        // Then
        assertEquals(Json.parseToJsonElement(greyLottieJson("ruth")), Json.parseToJsonElement(grey))
    }

    @Test
    fun `GIVEN a color of three mixed channels WHEN making the grey copy THEN weighs each one`() {
        // Given
        val lottie = """{"ty":"fl","c":{"a":0,"k":[0.2,0.4,0.6]}}"""

        // When
        val grey = createGrey(lottie)

        // Then
        assertEquals(
            Json.parseToJsonElement("""{"ty":"fl","c":{"a":0,"k":[0.3719,0.3719,0.3719]}}"""),
            Json.parseToJsonElement(grey),
        )
    }

    @Test
    fun `GIVEN a last keyframe with no color WHEN making the grey copy THEN keeps it as it is`() {
        // Given
        val lottie = """{"ty":"st","c":{"a":1,"k":[{"t":0,"s":[1,0,0,1]},{"t":30}]}}"""

        // When
        val grey = createGrey(lottie)

        // Then
        assertEquals(
            Json.parseToJsonElement(
                """{"ty":"st","c":{"a":1,"k":[{"t":0,"s":[0.2126,0.2126,0.2126,1]},{"t":30}]}}""",
            ),
            Json.parseToJsonElement(grey),
        )
    }

    @Test
    fun `GIVEN keyframes that also say where they end WHEN making the grey copy THEN greys both ends`() {
        // Given
        val lottie = """{"ty":"fl","c":{"a":1,"k":[{"t":0,"s":[1,0,0,1],"e":[0,1,0,1]}]}}"""

        // When
        val grey = createGrey(lottie)

        // Then
        assertEquals(
            Json.parseToJsonElement(
                """{"ty":"fl","c":{"a":1,"k":[{"t":0,"s":[0.2126,0.2126,0.2126,1],"e":[0.7152,0.7152,0.7152,1]}]}}""",
            ),
            Json.parseToJsonElement(grey),
        )
    }

    @Test
    fun `GIVEN a color that is not of a fill or a line WHEN making the grey copy THEN changes nothing`() {
        // Given
        val lottie = """{"ty":"tr","c":{"a":0,"k":[1,0,0,1]},"shapes":[{"ty":"fl","c":{"a":0,"k":[]}}]}"""

        // When
        val grey = createGrey(lottie)

        // Then
        assertEquals(Json.parseToJsonElement(lottie), Json.parseToJsonElement(grey))
    }

    private fun createGrey(lottie: String): String = greyMaker.createGrey(Json.parseToJsonElement(lottie).jsonObject)
}
