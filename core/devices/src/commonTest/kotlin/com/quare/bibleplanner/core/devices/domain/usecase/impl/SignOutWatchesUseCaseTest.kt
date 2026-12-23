package com.quare.bibleplanner.core.devices.domain.usecase.impl

import com.quare.bibleplanner.core.devices.domain.model.CurrentDeviceModel
import com.quare.bibleplanner.core.devices.domain.model.DeviceFormFactor
import com.quare.bibleplanner.core.devices.domain.model.DeviceModel
import com.quare.bibleplanner.core.devices.domain.usecase.SignOutDevice
import com.quare.bibleplanner.core.devices.fake.FakeDevicesRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
internal class SignOutWatchesUseCaseTest {
    private val signOutLimit = 5.seconds
    private val phone = createDevice(
        id = "own-phone",
        formFactor = DeviceFormFactor.PHONE,
        isCurrentDevice = true,
    )
    private val firstWatch = createDevice(
        id = "watch-1",
        formFactor = DeviceFormFactor.WATCH,
    )
    private val secondWatch = createDevice(
        id = "watch-2",
        formFactor = DeviceFormFactor.WATCH,
    )
    private lateinit var useCase: SignOutWatchesUseCase
    private lateinit var signedOutRowIds: MutableList<String>

    @Test
    fun `GIVEN a phone among other devices WHEN signing the watches out THEN ends only the watch sessions`() = runTest {
        // Given
        val otherDevices = listOf(
            DeviceFormFactor.PHONE,
            DeviceFormFactor.TABLET,
            DeviceFormFactor.COMPUTER,
            DeviceFormFactor.UNKNOWN,
        ).map { formFactor ->
            createDevice(
                id = "other-$formFactor",
                formFactor = formFactor,
            )
        }
        prepareScenario(devices = flowOf(listOf(phone, firstWatch) + otherDevices + secondWatch))

        // When
        useCase()

        // Then
        assertEquals(
            expected = listOf(firstWatch.id, secondWatch.id),
            actual = signedOutRowIds,
        )
    }

    @Test
    fun `GIVEN a tablet WHEN signing the watches out THEN changes nothing`() = runTest {
        // Given
        val tablet = createDevice(
            id = "own-tablet",
            formFactor = DeviceFormFactor.TABLET,
            isCurrentDevice = true,
        )
        val otherPhone = createDevice(
            id = "other-phone",
            formFactor = DeviceFormFactor.PHONE,
        )
        prepareScenario(
            devices = flowOf(listOf(tablet, otherPhone, firstWatch)),
            formFactor = DeviceFormFactor.TABLET,
        )

        // When
        useCase()

        // Then
        assertEquals(
            expected = emptyList(),
            actual = signedOutRowIds,
        )
    }

    @Test
    fun `GIVEN a computer WHEN signing the watches out THEN changes nothing`() = runTest {
        // Given
        val computer = createDevice(
            id = "own-computer",
            formFactor = DeviceFormFactor.COMPUTER,
            isCurrentDevice = true,
        )
        val otherPhone = createDevice(
            id = "other-phone",
            formFactor = DeviceFormFactor.PHONE,
        )
        prepareScenario(
            devices = flowOf(listOf(computer, otherPhone, firstWatch)),
            formFactor = DeviceFormFactor.COMPUTER,
        )

        // When
        useCase()

        // Then
        assertEquals(
            expected = emptyList(),
            actual = signedOutRowIds,
        )
    }

    @Test
    fun `GIVEN a phone missing from the list WHEN signing the watches out THEN still ends their sessions`() = runTest {
        // Given
        prepareScenario(devices = flowOf(listOf(firstWatch)))

        // When
        useCase()

        // Then
        assertEquals(
            expected = listOf(firstWatch.id),
            actual = signedOutRowIds,
        )
    }

    @Test
    fun `GIVEN a tablet listed as a phone WHEN signing the watches out THEN changes nothing`() = runTest {
        // Given
        prepareScenario(
            devices = flowOf(listOf(phone, firstWatch)),
            formFactor = DeviceFormFactor.TABLET,
        )

        // When
        useCase()

        // Then
        assertEquals(
            expected = emptyList(),
            actual = signedOutRowIds,
        )
    }

    @Test
    fun `GIVEN a phone without watches WHEN signing the watches out THEN ends no session`() = runTest {
        // Given
        prepareScenario(devices = flowOf(listOf(phone)))

        // When
        useCase()

        // Then
        assertEquals(
            expected = emptyList(),
            actual = signedOutRowIds,
        )
    }

    @Test
    fun `GIVEN a watch that fails to sign out WHEN signing the watches out THEN still signs the others out`() =
        runTest {
            // Given
            prepareScenario(
                devices = flowOf(listOf(phone, firstWatch, secondWatch)),
                onSignOut = { rowId ->
                    if (rowId == firstWatch.id) {
                        Result.failure(IllegalStateException("offline"))
                    } else {
                        Result.success(Unit)
                    }
                },
            )

            // When
            useCase()

            // Then
            assertEquals(
                expected = listOf(firstWatch.id, secondWatch.id),
                actual = signedOutRowIds,
            )
        }

    @Test
    fun `GIVEN a server that never answers WHEN signing the watches out THEN gives up after the limit`() = runTest {
        // Given
        prepareScenario(
            devices = flowOf(listOf(phone, firstWatch)),
            onSignOut = { awaitCancellation() },
        )

        // When
        useCase()

        // Then
        assertEquals(
            expected = signOutLimit.inWholeMilliseconds,
            actual = currentTime,
        )
    }

    @Test
    fun `GIVEN a watch that never answers WHEN signing the watches out THEN still asks for the others`() = runTest {
        // Given
        prepareScenario(
            devices = flowOf(listOf(phone, firstWatch, secondWatch)),
            onSignOut = { rowId ->
                if (rowId == firstWatch.id) awaitCancellation() else Result.success(Unit)
            },
        )

        // When
        useCase()

        // Then
        assertEquals(
            expected = listOf(firstWatch.id, secondWatch.id),
            actual = signedOutRowIds,
        )
    }

    @Test
    fun `GIVEN devices that never load WHEN signing the watches out THEN gives up after the limit`() = runTest {
        // Given
        prepareScenario(devices = flow { awaitCancellation() })

        // When
        useCase()

        // Then
        assertEquals(
            expected = signOutLimit.inWholeMilliseconds,
            actual = currentTime,
        )
    }

    @Test
    fun `GIVEN devices that cannot be read WHEN signing the watches out THEN does not block the sign out`() = runTest {
        // Given
        prepareScenario(devices = flow { error("database unavailable") })

        // When
        val result = runCatching { useCase() }

        // Then
        assertEquals(
            expected = Result.success(Unit),
            actual = result,
        )
    }

    @Test
    fun `GIVEN a watch only the server knows WHEN signing the watches out THEN ends its session`() = runTest {
        // Given
        prepareScenario(
            devices = flowOf(listOf(phone)),
            onFetch = { Result.success(listOf(phone, firstWatch)) },
        )

        // When
        useCase()

        // Then
        assertEquals(
            expected = listOf(firstWatch.id),
            actual = signedOutRowIds,
        )
    }

    @Test
    fun `GIVEN a server that never lists the devices WHEN signing the watches out THEN uses the ones known here`() =
        runTest {
            // Given
            prepareScenario(
                devices = flowOf(listOf(phone, firstWatch)),
                onFetch = { awaitCancellation() },
            )

            // When
            useCase()

            // Then
            assertEquals(
                expected = listOf(firstWatch.id),
                actual = signedOutRowIds,
            )
        }

    private fun createDevice(
        id: String,
        formFactor: DeviceFormFactor,
        isCurrentDevice: Boolean = false,
    ): DeviceModel = DeviceModel(
        id = id,
        deviceId = "device-$id",
        name = id,
        formFactor = formFactor,
        locationCity = null,
        locationCountry = null,
        lastActiveAt = Instant.parse("2026-12-01T12:00:00Z"),
        isCurrentDevice = isCurrentDevice,
    )

    private fun prepareScenario(
        devices: Flow<List<DeviceModel>>,
        formFactor: DeviceFormFactor = DeviceFormFactor.PHONE,
        onFetch: suspend () -> Result<List<DeviceModel>> = { Result.failure(IllegalStateException("offline")) },
        onSignOut: suspend (String) -> Result<Unit> = { Result.success(Unit) },
    ) {
        signedOutRowIds = mutableListOf()
        useCase = SignOutWatchesUseCase(
            getCurrentDevice = {
                CurrentDeviceModel(
                    name = "This device",
                    platform = "android",
                    formFactor = formFactor,
                )
            },
            devicesRepository = FakeDevicesRepository(
                observedDevices = devices,
                onFetch = onFetch,
            ),
            signOutDevice = SignOutDevice { rowId ->
                signedOutRowIds += rowId
                onSignOut(rowId)
            },
        )
    }
}
