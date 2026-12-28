package com.quare.bibleplanner.core.provider.measurementprotocol

// Why: platform is what tells apart, in the reports, the apps whose events share a data stream.
data class MeasurementProtocolConfig(
    val measurementId: String,
    val apiSecret: String,
    val platform: String,
) {
    // Why: a build without the keys, such as CI's, has nowhere to send its events.
    val isComplete: Boolean
        get() = measurementId.isNotBlank() && apiSecret.isNotBlank()
}
