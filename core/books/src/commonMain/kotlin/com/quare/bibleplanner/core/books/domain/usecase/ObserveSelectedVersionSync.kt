package com.quare.bibleplanner.core.books.domain.usecase

fun interface ObserveSelectedVersionSync {
    suspend operator fun invoke()
}
