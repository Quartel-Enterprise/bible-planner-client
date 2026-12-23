package com.quare.bibleplanner.core.devices.domain.usecase.impl

import com.quare.bibleplanner.core.devices.data.DeviceInfoProvider
import com.quare.bibleplanner.core.devices.domain.model.CurrentDeviceModel
import com.quare.bibleplanner.core.devices.domain.model.DeviceFormFactor
import kotlin.test.Test
import kotlin.test.assertEquals

internal class GetCurrentDeviceUseCaseTest {
    private val deviceInfoProvider = DeviceInfoProvider()
    private val useCase = GetCurrentDeviceUseCase(deviceInfoProvider)

    @Test
    fun `GIVEN this device WHEN getting it THEN returns its own name and platform and form factor`() {
        // Given
        val expected = CurrentDeviceModel(
            name = deviceInfoProvider.deviceName,
            platform = "desktop",
            formFactor = DeviceFormFactor.COMPUTER,
        )

        // When
        val device = useCase()

        // Then
        assertEquals(
            expected = expected,
            actual = device,
        )
    }
}
