package com.quare.bibleplanner.core.network.data.utils

// Why: whether an Error thrown while sending a request is this platform's engine saying the request failed.
internal expect fun isTransportFailure(error: Error): Boolean
