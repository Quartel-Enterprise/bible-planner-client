package com.quare.bibleplanner.core.covers.domain.usecase

import kotlinx.coroutines.flow.Flow

// Why: off until the art is published, and then the screens keep today's icons.
fun interface ObserveCoversEnabled {
    operator fun invoke(): Flow<Boolean>
}
