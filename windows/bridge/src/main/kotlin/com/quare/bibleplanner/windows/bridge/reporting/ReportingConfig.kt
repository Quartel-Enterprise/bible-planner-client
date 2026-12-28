package com.quare.bibleplanner.windows.bridge.reporting

import java.util.Properties

// Why: where the app that ships sends what it reports. Gradle writes it into the jar from local.properties.
internal data class ReportingConfig(
    val measurementId: String,
    val apiSecret: String,
    val sentryDsn: String,
    val appVersion: String,
) {
    companion object {
        private const val RESOURCE = "/reporting.properties"

        fun read(): ReportingConfig {
            val properties = Properties()
            ReportingConfig::class.java
                .getResourceAsStream(RESOURCE)
                ?.reader()
                ?.use(properties::load)
            return from(properties)
        }

        // Why: a build without a key, such as CI's, leaves its value blank, which turns that report off.
        fun from(properties: Properties): ReportingConfig = ReportingConfig(
            measurementId = properties.getProperty("measurementId").orEmpty().trim(),
            apiSecret = properties.getProperty("apiSecret").orEmpty().trim(),
            sentryDsn = properties.getProperty("sentryDsn").orEmpty().trim(),
            appVersion = properties.getProperty("appVersion").orEmpty().trim(),
        )
    }
}
