package com.quare.bibleplanner.core.utils

// Why: a cause may lead back to its own start.
private const val MAX_CAUSES = 10

// Why: this failure and what caused it, since a caller may wrap in its own exception the one that says what happened.
fun Throwable.getCauses(): Sequence<Throwable> = generateSequence(this) { throwable -> throwable.cause }
    .take(MAX_CAUSES)
