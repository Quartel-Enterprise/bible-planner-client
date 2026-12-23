package com.quare.bibleplanner.core.watch.presentation

// Why: a tap goes to the next option and back to the first, since a list wouldn't fit under the finger.
internal fun <T> List<T>.getNextAfter(current: T): T = this[(indexOf(current) + 1) % size]
