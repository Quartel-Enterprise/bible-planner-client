package com.quare.bibleplanner.core.verseannotations.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * Why: a column per value, each holding the whole numbers left by the previous point, takes a third of the text a list
 * of points does. A column the stroke has no values for is left out.
 */
@Serializable
internal data class NoteStrokeDto(
    @SerialName("tool") val tool: String,
    @SerialName("color") val color: String,
    @SerialName("width") val width: Int,
    @SerialName("curve") val curve: String,
    @SerialName("x") val x: List<Int>,
    @SerialName("y") val y: List<Int>,
    @SerialName("t") val timeOffsets: List<Int>,
    @SerialName("w") val tipWidths: List<Int>?,
    @SerialName("h") val tipHeights: List<Int>?,
    @SerialName("o") val tipOpacities: List<Int>?,
    @SerialName("f") val touchForces: List<Int>?,
    @SerialName("az") val azimuths: List<Int>?,
    @SerialName("al") val altitudes: List<Int>?,
)
