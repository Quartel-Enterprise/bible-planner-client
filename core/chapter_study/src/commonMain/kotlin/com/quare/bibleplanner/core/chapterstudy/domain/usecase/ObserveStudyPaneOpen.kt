package com.quare.bibleplanner.core.chapterstudy.domain.usecase

import kotlinx.coroutines.flow.Flow

fun interface ObserveStudyPaneOpen {
    operator fun invoke(): Flow<Boolean>
}
