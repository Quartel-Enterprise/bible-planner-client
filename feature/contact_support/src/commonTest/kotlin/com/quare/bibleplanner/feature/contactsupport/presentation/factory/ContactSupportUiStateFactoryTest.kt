package com.quare.bibleplanner.feature.contactsupport.presentation.factory

import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.user.data.mapper.SessionUserMapper
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.contactsupport.domain.model.SupportAccountStatusModel
import com.quare.bibleplanner.feature.contactsupport.presentation.model.ContactSupportUiState
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import software.quare.loadable.Loadable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
internal class ContactSupportUiStateFactoryTest {
    private lateinit var factory: ContactSupportUiStateFactory

    @Test
    fun `GIVEN a WhatsApp number WHEN creating the initial state THEN it has no number yet`() {
        // Given
        prepareScenario(numberFlow = flowOf(NUMBER))

        // When
        val state = factory.createInitialState()

        // Then
        assertNull(state.whatsAppNumber)
    }

    @Test
    fun `GIVEN a WhatsApp number WHEN observing the state THEN it has the number beside the rest`() = runTest {
        // Given
        prepareScenario(numberFlow = flowOf(NUMBER))

        // When
        val states = observeStates()

        // Then
        assertEquals(loadedState(whatsAppNumber = NUMBER), states.last())
    }

    @Test
    fun `GIVEN a WhatsApp number still unknown WHEN observing the state THEN the rest loads without it`() = runTest {
        // Given
        prepareScenario(numberFlow = MutableSharedFlow())

        // When
        val states = observeStates()

        // Then
        assertEquals(loadedState(whatsAppNumber = null), states.last())
    }

    @Test
    fun `GIVEN an open screen without WhatsApp WHEN a number arrives THEN only the number changes`() = runTest {
        // Given
        val numberFlow = MutableStateFlow<String?>(null)
        prepareScenario(numberFlow = numberFlow)
        val states = observeStates()

        // When
        numberFlow.value = NUMBER
        runCurrent()

        // Then
        assertEquals(loadedState(whatsAppNumber = NUMBER), states.last())
    }

    @Test
    fun `GIVEN an open screen with WhatsApp WHEN the number goes away THEN only the number changes`() = runTest {
        // Given
        val numberFlow = MutableStateFlow<String?>(NUMBER)
        prepareScenario(numberFlow = numberFlow)
        val states = observeStates()

        // When
        numberFlow.value = null
        runCurrent()

        // Then
        assertEquals(loadedState(whatsAppNumber = null), states.last())
    }

    private fun loadedState(whatsAppNumber: String?): ContactSupportUiState = ContactSupportUiState(
        accountStatusModel = SupportAccountStatusModel.LoggedOut,
        subscriptionStatus = Loadable.Loaded(SubscriptionStatus.Free),
        selectedLanguage = Loadable.Loaded(Language.PORTUGUESE_BRAZIL),
        appVersion = factory.createInitialState().appVersion,
        platform = Platform.Android,
        whatsAppNumber = whatsAppNumber,
    )

    private fun TestScope.observeStates(): List<ContactSupportUiState> {
        val states = mutableListOf<ContactSupportUiState>()
        backgroundScope.launch { factory.create().collect(states::add) }
        runCurrent()
        return states
    }

    private fun prepareScenario(numberFlow: Flow<String?>) {
        factory = ContactSupportUiStateFactory(
            getSubscriptionStatusFlow = { flowOf(SubscriptionStatus.Free) },
            getAppLanguageFlow = { flowOf(Language.PORTUGUESE_BRAZIL) },
            sessionStatus = MutableStateFlow(SessionStatus.NotAuthenticated()),
            sessionUserMapper = SessionUserMapper(),
            observeSupportWhatsAppNumber = { numberFlow },
            platform = Platform.Android,
        )
    }

    private companion object {
        const val NUMBER = "5531900000000"
    }
}
