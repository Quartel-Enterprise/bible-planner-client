package com.quare.bibleplanner.core.connection.domain

interface ConnectionOutcomeRecorder {
    fun recordAnswer()

    fun recordServerTrouble()

    fun recordNoAnswer()
}
