package com.quare.bibleplanner.windows.bridge.screen.signin

import com.quare.bibleplanner.core.devsignin.domain.model.TestAccount
import com.quare.bibleplanner.feature.login.domain.model.LoginProvider
import com.quare.bibleplanner.feature.login.presentation.model.LoginError
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class LoginStateTest {
    @Test
    fun `GIVEN a login that failed and is being tried again WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = LoginState(
            providers = listOf(LoginProvider.GOOGLE, LoginProvider.APPLE),
            loadingProvider = LoginProvider.GOOGLE,
            testAccounts = listOf(TestAccount.FREE, TestAccount.PRO),
            loadingTestAccount = null,
            isSigningIn = true,
            error = LoginError.CONNECTION,
            privacyUrl = "https://www.bibleplanner.app/privacy",
            termsUrl = "https://www.bibleplanner.app/terms",
        )

        // When
        val json = Json.encodeToString(LoginState.serializer(), state)

        // Then
        assertEquals(readContractLines("login-state.json").single(), json)
    }
}
