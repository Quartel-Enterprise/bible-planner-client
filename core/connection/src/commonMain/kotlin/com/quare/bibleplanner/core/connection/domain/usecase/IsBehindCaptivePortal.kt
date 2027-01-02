package com.quare.bibleplanner.core.connection.domain.usecase

// Why: only Android tells apps about it. Apple's systems open the network's sign-in page by themselves.
fun interface IsBehindCaptivePortal {
    operator fun invoke(): Boolean
}
