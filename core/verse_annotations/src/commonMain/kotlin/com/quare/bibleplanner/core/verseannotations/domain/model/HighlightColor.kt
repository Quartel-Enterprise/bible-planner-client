package com.quare.bibleplanner.core.verseannotations.domain.model

private const val CUSTOM_PREFIX = "c"
private const val KEY_SEPARATOR = ":"
private const val CUSTOM_KEY_PARTS = 3
private const val ZERO = '0'
private const val SATURATION_CODE_BASE = 10

/*
 * Why: a custom colour carries its HSL components in the key so a highlight renders on devices
 * whose palette never had that colour.
 */
sealed interface HighlightColor {
    val key: String
    val requiresPro: Boolean

    data class Preset(
        val preset: PresetHighlightColor,
    ) : HighlightColor {
        override val key: String = preset.key
        override val requiresPro: Boolean = preset.requiresPro
    }

    data class Custom(
        val hue: Int,
        val saturation: Int,
        val lightness: Int,
    ) : HighlightColor {
        /*
         * Why: versions up to 2.15 read a custom key only as "c:<int>:<int>" and hide the highlight of any other
         * shape, drawing every custom colour at DEFAULT_SATURATION. So the saturation travels as leading zeros,
         * which those versions parse away: the tens of its code before the hue, the units before the lightness.
         * The code is the distance from DEFAULT_SATURATION, so a colour at that saturation keeps the key it
         * always had ("c:265:62"), and "c:00265:062" is the same hue and lightness at saturation 0.
         */
        override val key: String = getSaturationCode(saturation).let { code ->
            listOf(
                CUSTOM_PREFIX,
                ZERO.toString().repeat(code / SATURATION_CODE_BASE) + hue,
                ZERO.toString().repeat(code % SATURATION_CODE_BASE) + lightness,
            ).joinToString(KEY_SEPARATOR)
        }
        override val requiresPro: Boolean = true

        // Why: the lightness range keeps verse text legible over the colour; saturation doesn't affect it.
        companion object {
            const val DEFAULT_SATURATION = 80
            const val MIN_SATURATION = 0
            const val MAX_SATURATION = 100
            const val MIN_LIGHTNESS = 30
            const val MAX_LIGHTNESS = 85
            private const val SATURATION_CODES = MAX_SATURATION + 1

            private fun getSaturationCode(saturation: Int): Int =
                (saturation - DEFAULT_SATURATION).mod(SATURATION_CODES)

            // Why: zeros no version writes fall back to the saturation every older version draws.
            internal fun getSaturation(
                hueZeros: Int,
                lightnessZeros: Int,
            ): Int {
                val code = hueZeros * SATURATION_CODE_BASE + lightnessZeros
                val isCode = lightnessZeros < SATURATION_CODE_BASE && code < SATURATION_CODES
                return if (isCode) (DEFAULT_SATURATION + code).mod(SATURATION_CODES) else DEFAULT_SATURATION
            }
        }
    }

    companion object {
        fun fromKey(key: String): HighlightColor? {
            val preset = PresetHighlightColor.entries.find { it.key == key }
            if (preset != null) return Preset(preset)
            val parts = key.split(KEY_SEPARATOR)
            if (parts.size != CUSTOM_KEY_PARTS || parts.first() != CUSTOM_PREFIX) return null
            val hue = parts[1].toIntOrNull() ?: return null
            val lightness = parts[2].toIntOrNull() ?: return null
            return Custom(
                hue = hue,
                saturation = Custom.getSaturation(
                    hueZeros = parts[1].countLeadingZeros(),
                    lightnessZeros = parts[2].countLeadingZeros(),
                ),
                lightness = lightness,
            )
        }

        // Why: the last digit is the number itself, so "000" is a zero with two leading zeros.
        private fun String.countLeadingZeros(): Int = dropLast(1).takeWhile { char -> char == ZERO }.length
    }
}
