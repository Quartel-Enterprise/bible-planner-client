package com.quare.bibleplanner.feature.read.presentation.model

// Why: what a click does to the verses already selected where a keyboard can say it; a tap always toggles.
enum class VersePick {
    ONLY,
    TOGGLE,
    RANGE,
}
