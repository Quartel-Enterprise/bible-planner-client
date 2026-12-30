package com.quare.bibleplanner.feature.read.domain.usecase

import com.quare.bibleplanner.feature.read.domain.model.ReadingBibleModel
import kotlinx.coroutines.flow.Flow

fun interface ObserveReadingBible {
    operator fun invoke(): Flow<ReadingBibleModel>
}
