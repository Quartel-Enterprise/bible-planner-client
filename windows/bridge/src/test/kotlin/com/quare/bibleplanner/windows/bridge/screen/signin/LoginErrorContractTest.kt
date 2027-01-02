package com.quare.bibleplanner.windows.bridge.screen.signin

import com.quare.bibleplanner.feature.login.presentation.model.LoginError
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlin.test.Test
import kotlin.test.assertEquals

internal class LoginErrorContractTest {
    @Test
    fun `GIVEN every login error WHEN comparing with the contract THEN the app knows each one`() {
        // Given
        val errors = LoginError.entries.map { error -> "\"${error.name}\"" }

        // When
        val contract = readContractLines("login-errors.jsonl")

        // Then
        assertEquals(errors, contract)
    }
}
