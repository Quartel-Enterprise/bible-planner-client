package com.quare.bibleplanner.feature.verse.selectionmenu.presentation.utils

import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.CustomColorCodeError
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.CustomColorInput
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.CustomColorUiModel
import kotlin.math.abs
import kotlin.math.roundToInt

/*
 * Why: a highlight colour is stored as a whole hue, saturation and lightness, with the lightness kept where verse
 * text stays legible over it. A typed code is therefore read for the three, the lightness is brought into that
 * range with the colour's chroma kept, and the colour kept is the nearest one the palette can hold.
 */
internal class CustomColorCodeEditor {
    private val saturationRange = HighlightColor.Custom.MIN_SATURATION..HighlightColor.Custom.MAX_SATURATION
    private val lightnessRange = HighlightColor.Custom.MIN_LIGHTNESS..HighlightColor.Custom.MAX_LIGHTNESS

    // Why: a drag that ends outside the square or the bar still lands on a colour the palette can hold.
    fun fromSliders(
        hue: Int,
        saturation: Int,
        lightness: Int,
    ): CustomColorUiModel {
        val storedHue = hue.coerceIn(0..FULL_TURN)
        val storedSaturation = saturation.coerceIn(saturationRange)
        val storedLightness = lightness.coerceIn(lightnessRange)
        return CustomColorUiModel(
            hue = storedHue,
            saturation = storedSaturation,
            lightness = storedLightness,
            code = toHex(
                hue = storedHue,
                saturation = storedSaturation,
                lightness = storedLightness,
            ),
            codeError = null,
            isApplyEnabled = true,
            input = CustomColorInput.SLIDERS,
        )
    }

    // Why: an unfinished code is not an error yet, it only keeps the colour from being applied.
    fun fromCode(
        code: String,
        current: CustomColorUiModel,
    ): CustomColorUiModel {
        val typed = current.copy(
            code = code,
            codeError = null,
            isApplyEnabled = false,
            input = CustomColorInput.CODE,
        )
        val channels = if (code.isRgbCode()) code.toRgbChannels() else code.toHexChannels()
        return when {
            channels == null -> typed.copy(codeError = CustomColorCodeError.NOT_A_CODE)

            channels.any { channel -> channel > MAX_CHANNEL } -> typed.copy(
                codeError = CustomColorCodeError.RGB_OUT_OF_RANGE,
            )

            channels.size < CHANNEL_COUNT -> typed

            else -> {
                val lightness = getLightness(channels).coerceIn(lightnessRange)
                typed.copy(
                    hue = getHue(channels) ?: current.hue,
                    saturation = getSaturation(
                        channels = channels,
                        lightness = lightness,
                    ),
                    lightness = lightness,
                    isApplyEnabled = true,
                )
            }
        }
    }

    private fun String.isRgbCode(): Boolean = trim().let { text ->
        text.startsWith(
            prefix = RGB_PREFIX,
            ignoreCase = true,
        ) ||
            text.isRgbPrefixStart() ||
            text.any { char -> char == ',' || char == ' ' }
    }

    // Why: "r" and "rg" are the start of "rgb(", not a wrong code.
    private fun String.isRgbPrefixStart(): Boolean = isNotEmpty() &&
        RGB_PREFIX.startsWith(
            prefix = this,
            ignoreCase = true,
        )

    // Why: null means the text can never become a code; fewer than three channels means it is still being typed.
    private fun String.toRgbChannels(): List<Int>? {
        if (trim().isRgbPrefixStart()) return emptyList()
        val parts = trim()
            .lowercase()
            .removePrefix(RGB_PREFIX)
            .trim('(', ')', ' ')
            .split(',', ' ')
            .filter(String::isNotEmpty)
        val isNumeric = parts.all { part -> part.length <= MAX_CHANNEL_DIGITS && part.all(Char::isDigit) }
        return if (isNumeric && parts.size <= CHANNEL_COUNT) parts.map(String::toInt) else null
    }

    private fun String.toHexChannels(): List<Int>? {
        val digits = trim().removePrefix(HEX_PREFIX)
        val isHex = digits.length <= HEX_LENGTH && digits.all { char -> char.digitToIntOrNull(HEX_RADIX) != null }
        return when {
            !isHex -> null
            digits.length < HEX_LENGTH -> emptyList()
            else -> digits.chunked(HEX_CHANNEL_LENGTH).map { channel -> channel.toInt(HEX_RADIX) }
        }
    }

    // Why: a grey has no hue of its own, so the picker keeps the one it had.
    private fun getHue(channels: List<Int>): Int? {
        val (red, green, blue) = channels.map { channel -> channel / MAX_CHANNEL.toFloat() }
        val max = maxOf(red, green, blue)
        val delta = max - minOf(red, green, blue)
        if (delta == 0f) return null
        val sector = when (max) {
            red -> ((green - blue) / delta).mod(HUE_SECTORS)
            green -> (blue - red) / delta + GREEN_SECTOR
            else -> (red - green) / delta + BLUE_SECTOR
        }
        return (sector * SECTOR_DEGREES).roundToInt().mod(FULL_TURN)
    }

    private fun getLightness(channels: List<Int>): Int =
        ((channels.max() + channels.min()) / (2 * MAX_CHANNEL.toFloat()) * PERCENT).roundToInt()

    /*
     * Why: the saturation that keeps the typed colour's chroma at the lightness it is stored with. The typed colour's
     * own saturation is unstable near black and white, where an almost white code would be kept as a vivid colour.
     */
    private fun getSaturation(
        channels: List<Int>,
        lightness: Int,
    ): Int {
        val chroma = (channels.max() - channels.min()) / MAX_CHANNEL.toFloat()
        val room = 1 - abs(2 * lightness / PERCENT - 1)
        return (chroma / room * PERCENT).roundToInt().coerceIn(saturationRange)
    }

    private fun toHex(
        hue: Int,
        saturation: Int,
        lightness: Int,
    ): String {
        val light = lightness / PERCENT
        val chroma = (1 - abs(2 * light - 1)) * saturation / PERCENT
        val sector = hue.mod(FULL_TURN) / SECTOR_DEGREES
        val second = chroma * (1 - abs(sector.mod(2f) - 1))
        val (red, green, blue) = when (sector.toInt()) {
            0 -> listOf(chroma, second, 0f)
            1 -> listOf(second, chroma, 0f)
            2 -> listOf(0f, chroma, second)
            3 -> listOf(0f, second, chroma)
            4 -> listOf(second, 0f, chroma)
            else -> listOf(chroma, 0f, second)
        }
        val base = light - chroma / 2
        return listOf(red, green, blue).joinToString(
            separator = "",
            prefix = HEX_PREFIX,
        ) { channel ->
            // Why: a channel that lands on a half (25.5) falls just under it in floating point and would round down.
            ((channel + base) * MAX_CHANNEL + ROUNDING_SLACK)
                .roundToInt()
                .toString(HEX_RADIX)
                .padStart(
                    length = HEX_CHANNEL_LENGTH,
                    padChar = '0',
                ).uppercase()
        }
    }

    private companion object {
        const val PERCENT = 100f
        const val MAX_CHANNEL = 255
        const val MAX_CHANNEL_DIGITS = 9
        const val ROUNDING_SLACK = 0.001f
        const val CHANNEL_COUNT = 3
        const val HEX_PREFIX = "#"
        const val HEX_LENGTH = 6
        const val HEX_CHANNEL_LENGTH = 2
        const val HEX_RADIX = 16
        const val RGB_PREFIX = "rgb"
        const val FULL_TURN = 360
        const val SECTOR_DEGREES = 60f
        const val HUE_SECTORS = 6f
        const val GREEN_SECTOR = 2f
        const val BLUE_SECTOR = 4f
    }
}
