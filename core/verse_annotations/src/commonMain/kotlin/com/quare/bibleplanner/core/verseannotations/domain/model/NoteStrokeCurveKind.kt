package com.quare.bibleplanner.core.verseannotations.domain.model

/*
 * Why: PencilKit keeps the control points of a uniform cubic B-spline, which the line only comes near, and androidx.ink
 * the touches the line goes through. Each stroke says which it holds, so neither platform changes the other's shape.
 */
enum class NoteStrokeCurveKind {
    SAMPLES,
    SPLINE_CONTROL_POINTS,
}
