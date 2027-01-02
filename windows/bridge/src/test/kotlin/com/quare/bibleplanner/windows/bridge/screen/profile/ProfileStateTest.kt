package com.quare.bibleplanner.windows.bridge.screen.profile

import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import com.quare.bibleplanner.windows.bridge.screen.connection.ConnectionCause
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ProfileStateTest {
    @Test
    fun `GIVEN the profile of who is logged in WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = ProfileState(
            account = AccountState(
                status = AccountStatus.LoggedIn,
                name = "Ana",
                email = "ana@example.com",
                photoUrl = "https://example.com/ana.png",
            ),
            canBecomePro = true,
            isPro = true,
            canDonate = true,
            annotations = AnnotationsSummaryState(
                highlightCount = 2,
                savedCount = 1,
                noteCount = 3,
                otherVersions = listOf(
                    OtherVersionCountState(
                        abbreviation = "NAA",
                        count = 4,
                    ),
                ),
            ),
            theme = Theme.DARK,
            locale = "pt-BR",
            bibleVersion = "A version",
            downloadProgress = 0.5f,
            startDate = LocalDate.parse("2026-01-05"),
            today = LocalDate.parse("2026-12-26"),
            readingReminder = ReminderSummaryState(
                isOn = true,
                time = LocalTime.parse("08:30"),
            ),
            studySuggestion = StudySuggestionSummary.Banner,
            hasInstagram = true,
            appVersion = "2.17.0",
            isCheckingForUpdate = true,
            connectionTrouble = ConnectionCause.Server,
        )

        // When
        val json = Json.encodeToString(ProfileState.serializer(), state)

        // Then
        assertEquals(readContractLines("profile-state.json").single(), json)
    }
}
