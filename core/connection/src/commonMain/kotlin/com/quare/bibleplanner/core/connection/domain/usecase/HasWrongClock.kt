package com.quare.bibleplanner.core.connection.domain.usecase

fun interface HasWrongClock {
    operator fun invoke(): Boolean
}
