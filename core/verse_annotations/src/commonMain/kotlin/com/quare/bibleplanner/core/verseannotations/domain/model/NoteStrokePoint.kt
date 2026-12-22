package com.quare.bibleplanner.core.verseannotations.domain.model

/*
 * Why: a value the device didn't measure (a finger's tilt) or the platform doesn't keep (androidx.ink has no width per
 * point) is null, for every point of the stroke alike. Positions and widths are in canvas units; the angles are in
 * radians, the azimuth from the positive x axis towards the positive y one, the altitude from the surface up to a pen
 * standing on it; a force of 1 is an average touch.
 */
data class NoteStrokePoint(
    val positionX: Double,
    val positionY: Double,
    val timeOffsetMillis: Long,
    val tipWidth: Double?,
    val tipHeight: Double?,
    val tipOpacity: Double?,
    val touchForce: Double?,
    val penAzimuth: Double?,
    val penAltitude: Double?,
)
