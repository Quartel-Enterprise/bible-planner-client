package com.quare.bibleplanner.core.devices.data

import com.quare.bibleplanner.core.devices.domain.model.DeviceFormFactor
import platform.WatchKit.WKInterfaceDevice

internal actual class DeviceInfoProvider actual constructor() {
    actual val deviceName: String
        get() = WKInterfaceDevice.currentDevice().name

    actual val platform: String
        get() = PLATFORM_WATCH_OS

    actual val formFactor: DeviceFormFactor
        get() = DeviceFormFactor.WATCH

    private companion object {
        const val PLATFORM_WATCH_OS = "watchos"
    }
}
