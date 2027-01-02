package com.quare.bibleplanner.core.connection.domain.usecase

/*
 * Why: Android tells apps about it and the Windows app asks the network, which takes a request. Apple's systems open the
 * network's sign-in page by themselves.
 */
fun interface IsBehindCaptivePortal {
    suspend operator fun invoke(): Boolean
}
