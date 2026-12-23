package com.quare.bibleplanner.core.devices.domain.usecase.impl

import com.quare.bibleplanner.core.devices.data.DeviceInfoProvider
import com.quare.bibleplanner.core.devices.domain.model.CurrentDeviceModel
import com.quare.bibleplanner.core.devices.domain.usecase.GetCurrentDevice

internal class GetCurrentDeviceUseCase(
    private val deviceInfoProvider: DeviceInfoProvider,
) : GetCurrentDevice {
    override fun invoke(): CurrentDeviceModel = CurrentDeviceModel(
        name = deviceInfoProvider.deviceName,
        platform = deviceInfoProvider.platform,
        formFactor = deviceInfoProvider.formFactor,
    )
}
