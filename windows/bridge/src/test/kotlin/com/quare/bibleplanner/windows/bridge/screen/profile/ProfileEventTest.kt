package com.quare.bibleplanner.windows.bridge.screen.profile

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ProfileEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("profile-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(ProfileEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                ProfileEvent.Open(item = ProfileItem.BecomePro),
                ProfileEvent.Open(item = ProfileItem.Donate),
                ProfileEvent.Open(item = ProfileItem.Annotations),
                ProfileEvent.Open(item = ProfileItem.Theme),
                ProfileEvent.Open(item = ProfileItem.Language),
                ProfileEvent.Open(item = ProfileItem.BibleVersion),
                ProfileEvent.Open(item = ProfileItem.StartDate),
                ProfileEvent.Open(item = ProfileItem.StudySuggestion),
                ProfileEvent.Open(item = ProfileItem.ReadingReminder),
                ProfileEvent.Open(item = ProfileItem.DeleteProgress),
                ProfileEvent.Open(item = ProfileItem.DeleteAccount),
                ProfileEvent.Open(item = ProfileItem.Instagram),
                ProfileEvent.Open(item = ProfileItem.Watch),
                ProfileEvent.Open(item = ProfileItem.MobileApp),
                ProfileEvent.Open(item = ProfileItem.Support),
                ProfileEvent.Open(item = ProfileItem.RateApp),
                ProfileEvent.Open(item = ProfileItem.ReleaseNotes),
                ProfileEvent.Open(item = ProfileItem.CheckForUpdate),
                ProfileEvent.Open(item = ProfileItem.Privacy),
                ProfileEvent.Open(item = ProfileItem.Terms),
                ProfileEvent.Open(item = ProfileItem.Connection),
                ProfileEvent.Login,
                ProfileEvent.Logout,
                ProfileEvent.OpenAccount,
                ProfileEvent.Edit,
                ProfileEvent.OpenPhoto,
                ProfileEvent.OpenSubscription,
            ),
            events,
        )
    }
}
