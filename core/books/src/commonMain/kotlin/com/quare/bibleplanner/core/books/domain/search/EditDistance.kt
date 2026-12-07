package com.quare.bibleplanner.core.books.domain.search

// Why: optimal string alignment counts swapping two neighbours as one slip, the most common typo after a wrong letter.
internal fun countEdits(
    first: String,
    second: String,
): Int {
    var beforePrevious = IntArray(second.length + 1)
    var previous = IntArray(second.length + 1) { it }
    var current = IntArray(second.length + 1)
    for (i in 1..first.length) {
        current[0] = i
        for (j in 1..second.length) {
            val cost = if (first[i - 1] == second[j - 1]) 0 else 1
            var best = minOf(
                previous[j] + 1,
                current[j - 1] + 1,
                previous[j - 1] + cost,
            )
            val isSwap = i > 1 && j > 1 && first[i - 1] == second[j - 2] && first[i - 2] == second[j - 1]
            if (isSwap) best = minOf(best, beforePrevious[j - 2] + 1)
            current[j] = best
        }
        val recycled = beforePrevious
        beforePrevious = previous
        previous = current
        current = recycled
    }
    return previous[second.length]
}
