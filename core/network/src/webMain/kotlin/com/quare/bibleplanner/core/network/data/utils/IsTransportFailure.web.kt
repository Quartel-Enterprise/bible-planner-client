package com.quare.bibleplanner.core.network.data.utils

/*
 * Why: the browser engine reports a rejected fetch as a kotlin.Error. Any Error from sending counts, so a Ktor
 * release that rewords it doesn't bring the endless loading back.
 */
internal actual fun isTransportFailure(error: Error): Boolean = true
