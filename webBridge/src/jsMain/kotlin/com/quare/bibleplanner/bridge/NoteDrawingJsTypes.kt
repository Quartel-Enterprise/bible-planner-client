@file:JsExport

package com.quare.bibleplanner.bridge

/*
 * Why: a drawing as the canvas draws it. Every stroke comes as the points its line goes through, whatever the device
 * that made it stored: x, y and widths have one value per point, in the canvas units of width and height, which the
 * screen scales to the room it has.
 */
class JsNoteDrawing internal constructor(
    val width: Double,
    val height: Double,
    val strokes: Array<JsNoteStroke>,
)

// Why: a null color is the theme's own ink; isMarker strokes are translucent and belong under the pen's.
class JsNoteStroke internal constructor(
    val isMarker: Boolean,
    val color: JsHighlightColor?,
    val x: DoubleArray,
    val y: DoubleArray,
    val widths: DoubleArray,
)
