package com.quare.bibleplanner.core.chapterlistening.domain.controller

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerModel

// Why: chapter listening and episodes run the same sleep timer over their own state.
internal interface ListeningSleepTimerHost {
    val sleepTimer: ListeningSleepTimerModel
    val isPlaying: Boolean
    val speed: Float

    fun setSleepTimer(timer: ListeningSleepTimerModel)

    suspend fun emitSleepTimerEnded()
}
