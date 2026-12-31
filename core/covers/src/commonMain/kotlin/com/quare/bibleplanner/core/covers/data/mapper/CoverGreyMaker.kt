package com.quare.bibleplanner.core.covers.data.mapper

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.roundToInt

/*
 * Why: the grey a cover starts in is the same Lottie file with every color of a fill ("fl") and of a line ("st")
 * replaced by its luminance. Drawing a second file is cheaper for the players than a filter over the colored one.
 */
internal class CoverGreyMaker {
    private val paintTypes = setOf("fl", "st")

    fun createGrey(lottie: JsonObject): String = createGrey(element = lottie).toString()

    private fun createGrey(element: JsonElement): JsonElement = when (element) {
        is JsonObject -> {
            val isPainted = (element[TYPE_KEY] as? JsonPrimitive)?.content in paintTypes
            JsonObject(
                element.mapValues { (key, value) ->
                    if (isPainted && key == COLOR_KEY) toGreyProperty(value) else createGrey(value)
                },
            )
        }

        is JsonArray -> JsonArray(element.map(::createGrey))

        is JsonPrimitive -> element
    }

    private fun toGreyProperty(property: JsonElement): JsonElement = property.mapKey(VALUE_KEY) { value ->
        if (value is JsonArray && value.firstOrNull() is JsonObject) {
            // Why: an animated color is a list of keyframes, with the color each starts at and, in older files, ends at.
            JsonArray(
                value.map { keyframe ->
                    keyframe
                        .mapKey(KEYFRAME_START_KEY, ::toGreyColor)
                        .mapKey(KEYFRAME_END_KEY, ::toGreyColor)
                },
            )
        } else {
            toGreyColor(value)
        }
    }

    private fun toGreyColor(color: JsonElement): JsonElement {
        if (color !is JsonArray || color.size < CHANNEL_COUNT) return color
        val (red, green, blue) = color.take(CHANNEL_COUNT).map { it.jsonPrimitive.double }
        val luminance = RED_WEIGHT * red + GREEN_WEIGHT * green + BLUE_WEIGHT * blue
        val grey = JsonPrimitive((luminance * PRECISION).roundToInt() / PRECISION)
        return JsonArray(List(CHANNEL_COUNT) { grey } + color.drop(CHANNEL_COUNT))
    }

    private fun JsonElement.mapKey(
        key: String,
        transform: (JsonElement) -> JsonElement,
    ): JsonElement = if (this is JsonObject && key in this) {
        JsonObject(this + (key to transform(getValue(key))))
    } else {
        this
    }

    private companion object {
        const val TYPE_KEY = "ty"
        const val COLOR_KEY = "c"
        const val VALUE_KEY = "k"
        const val KEYFRAME_START_KEY = "s"
        const val KEYFRAME_END_KEY = "e"
        const val CHANNEL_COUNT = 3
        const val RED_WEIGHT = 0.2126
        const val GREEN_WEIGHT = 0.7152
        const val BLUE_WEIGHT = 0.0722

        // Why: finer than the 256 steps of a screen, and it keeps the file as short as the colored one.
        const val PRECISION = 10_000.0
    }
}
