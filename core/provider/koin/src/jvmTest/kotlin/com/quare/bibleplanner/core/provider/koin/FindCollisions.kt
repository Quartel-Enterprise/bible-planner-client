package com.quare.bibleplanner.core.provider.koin

// Why: one key that two different types answer to; the same type seen twice, as by an expect and its actual, is not one.
internal fun <K> List<Pair<K, String?>>.findCollisions(): Map<K, Set<String?>> = groupBy(
    keySelector = { it.first },
    valueTransform = { it.second },
).mapValues { (_, types) -> types.toSet() }
    .filterValues { it.size > 1 }
