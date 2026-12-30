package com.quare.bibleplanner.core.episodes.domain.model

private const val INTRODUCTION_NUMBER = 0

// Why: a series counts from its introduction, which people know by its name rather than by a number.
fun isIntroduction(episodeNumber: Int): Boolean = episodeNumber == INTRODUCTION_NUMBER
