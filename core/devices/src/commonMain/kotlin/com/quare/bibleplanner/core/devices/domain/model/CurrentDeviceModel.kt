package com.quare.bibleplanner.core.devices.domain.model

data class CurrentDeviceModel(
    val name: String,
    val platform: String,
    val formFactor: DeviceFormFactor,
)
