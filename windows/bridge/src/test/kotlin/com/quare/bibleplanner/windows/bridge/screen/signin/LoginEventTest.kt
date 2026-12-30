package com.quare.bibleplanner.windows.bridge.screen.signin

import com.quare.bibleplanner.core.devsignin.domain.model.TestAccount
import com.quare.bibleplanner.feature.login.domain.model.LoginProvider
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class LoginEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("login-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(LoginEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                LoginEvent.SignIn(provider = LoginProvider.APPLE),
                LoginEvent.SignInToTestAccount(account = TestAccount.PRO),
                LoginEvent.Dismiss,
            ),
            events,
        )
    }
}
