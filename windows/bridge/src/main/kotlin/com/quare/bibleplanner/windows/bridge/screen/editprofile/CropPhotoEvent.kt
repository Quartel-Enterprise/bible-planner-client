package com.quare.bibleplanner.windows.bridge.screen.editprofile

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface CropPhotoEvent {
    @Serializable
    @SerialName("measure")
    data class Measure(
        val circleDiameter: Float,
    ) : CropPhotoEvent

    @Serializable
    @SerialName("move")
    data class Move(
        val x: Float,
        val y: Float,
        val zoomChange: Float,
    ) : CropPhotoEvent

    @Serializable
    @SerialName("zoom")
    data class Zoom(
        val zoom: Float,
    ) : CropPhotoEvent

    @Serializable
    @SerialName("flipHorizontal")
    data object FlipHorizontal : CropPhotoEvent

    @Serializable
    @SerialName("flipVertical")
    data object FlipVertical : CropPhotoEvent

    @Serializable
    @SerialName("rotate")
    data object Rotate : CropPhotoEvent

    @Serializable
    @SerialName("failToDecode")
    data object FailToDecode : CropPhotoEvent

    @Serializable
    @SerialName("confirm")
    data object Confirm : CropPhotoEvent

    @Serializable
    @SerialName("cancel")
    data object Cancel : CropPhotoEvent
}
