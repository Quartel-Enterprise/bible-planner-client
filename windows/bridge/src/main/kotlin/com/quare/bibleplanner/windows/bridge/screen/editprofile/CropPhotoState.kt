package com.quare.bibleplanner.windows.bridge.screen.editprofile

import kotlinx.serialization.Serializable

/*
 * Why: width and height are the photo's, 0 until it loads. It is drawn centered on the circle, its shorter side as long
 * as the diameter, then scaled (a negative scale mirrors it), turned by rotation in degrees and moved by the offsets.
 */
@Serializable
internal data class CropPhotoState(
    val path: String,
    val width: Int,
    val height: Int,
    val zoom: Float,
    val minZoom: Float,
    val maxZoom: Float,
    val offsetX: Float,
    val offsetY: Float,
    val rotation: Int,
    val scaleX: Float,
    val scaleY: Float,
)
