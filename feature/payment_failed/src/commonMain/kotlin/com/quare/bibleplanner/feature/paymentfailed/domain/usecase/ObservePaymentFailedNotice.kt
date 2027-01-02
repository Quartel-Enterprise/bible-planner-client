package com.quare.bibleplanner.feature.paymentfailed.domain.usecase

fun interface ObservePaymentFailedNotice {
    suspend operator fun invoke()
}
