package com.quare.bibleplanner.windows.bridge.screen.account

import com.quare.bibleplanner.core.devices.domain.model.DeviceFormFactor
import com.quare.bibleplanner.feature.accountdetails.presentation.model.LoginMethod
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class AccountDetailsStateTest {
    @Test
    fun `GIVEN a loaded account with its devices WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = AccountDetailsState(
            isLoading = false,
            name = "Ana",
            email = "ana@example.com",
            photoUrl = "https://example.com/ana.png",
            info = AccountInfoState(
                loginMethod = LoginMethod.GOOGLE,
                lastLoginDay = RelativeTimeState(
                    kind = RelativeTimeKind.Today,
                    count = null,
                    date = null,
                ),
                lastLoginTime = LocalTime.parse("14:05"),
                createdOn = LocalDate.parse("2026-01-05"),
            ),
            devices = listOf(
                DeviceState(
                    id = "1",
                    name = "PC",
                    formFactor = DeviceFormFactor.COMPUTER,
                    isCurrent = true,
                    location = "Recife, Brazil",
                    lastActive = RelativeTimeState(
                        kind = RelativeTimeKind.MinutesAgo,
                        count = 3,
                        date = null,
                    ),
                    isSigningOut = false,
                ),
                DeviceState(
                    id = "2",
                    name = "Phone",
                    formFactor = DeviceFormFactor.PHONE,
                    isCurrent = false,
                    location = null,
                    lastActive = RelativeTimeState(
                        kind = RelativeTimeKind.OnDate,
                        count = null,
                        date = LocalDate.parse("2026-12-01"),
                    ),
                    isSigningOut = true,
                ),
            ),
            isDevicesExpanded = true,
        )

        // When
        val json = Json.encodeToString(AccountDetailsState.serializer(), state)

        // Then
        assertEquals(readContractLines("account-details-state.json").single(), json)
    }
}
