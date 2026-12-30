package com.quare.bibleplanner.feature.read.domain.usecase

import kotlinx.coroutines.flow.Flow

// Why: whether a chapter that isn't here is to be downloaded without asking, as part of the first reading.
fun interface ObserveFirstReadingDownload {
    operator fun invoke(): Flow<Boolean>
}
