package com.quare.bibleplanner.core.network.data.utils

// Why: this engine throws IOException for a failed request, so an Error here is a real one.
internal actual fun isTransportFailure(error: Error): Boolean = false
