package com.quare.bibleplanner.core.devices.domain.usecase

import com.quare.bibleplanner.core.devices.domain.model.CurrentDeviceModel

fun interface GetCurrentDevice {
    operator fun invoke(): CurrentDeviceModel
}
