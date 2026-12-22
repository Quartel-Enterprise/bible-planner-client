package com.quare.bibleplanner.core.verseannotations.domain.usecase

// Why: turns the selected phrase into a selection of the verses it runs through.
fun interface SelectWholeVerses {
    operator fun invoke()
}
