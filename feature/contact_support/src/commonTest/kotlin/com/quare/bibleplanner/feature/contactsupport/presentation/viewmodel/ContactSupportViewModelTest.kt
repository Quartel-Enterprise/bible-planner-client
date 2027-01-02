package com.quare.bibleplanner.feature.contactsupport.presentation.viewmodel

import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.user.data.mapper.SessionUserMapper
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.contactsupport.presentation.factory.ContactSupportMailtoFactory
import com.quare.bibleplanner.feature.contactsupport.presentation.factory.ContactSupportUiStateFactory
import com.quare.bibleplanner.feature.contactsupport.presentation.model.ContactSupportUiAction
import com.quare.bibleplanner.feature.contactsupport.presentation.model.ContactSupportUiEvent
import com.quare.bibleplanner.feature.contactsupport.presentation.model.ContactSupportUiState
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class ContactSupportViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var viewModel: ContactSupportViewModel
    private lateinit var trackedEvents: List<Pair<String, Map<String, Any>>>
    private lateinit var linkRequests: List<Pair<String, ContactSupportUiState>>
    private lateinit var actions: List<ContactSupportUiAction>

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN account and subscription loading WHEN sending support email THEN logs event without params`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                sessionStatus = SessionStatus.Initializing,
                subscriptionStatusFlow = emptyFlow(),
            )

            // When
            viewModel.onEvent(ContactSupportUiEvent.OnSendEmailClick)

            // Then
            assertEquals(
                listOf("contact_support_email_opened" to emptyMap<String, Any>()),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a logged out free user WHEN sending the support email THEN logs is_logged_in and is_pro as false`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                sessionStatus = SessionStatus.NotAuthenticated(),
                subscriptionStatusFlow = flowOf(SubscriptionStatus.Free),
            )

            // When
            viewModel.onEvent(ContactSupportUiEvent.OnSendEmailClick)

            // Then
            assertEquals(
                listOf(
                    "contact_support_email_opened" to mapOf<String, Any>(
                        "is_logged_in" to false,
                        "is_pro" to false,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a loaded unknown subscription WHEN sending the support email THEN logs is_pro as false`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                sessionStatus = SessionStatus.NotAuthenticated(),
                subscriptionStatusFlow = flowOf(null),
            )

            // When
            viewModel.onEvent(ContactSupportUiEvent.OnSendEmailClick)

            // Then
            assertEquals(
                listOf(
                    "contact_support_email_opened" to mapOf<String, Any>(
                        "is_logged_in" to false,
                        "is_pro" to false,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a logged in pro user WHEN sending the support email THEN logs is_logged_in and is_pro as true`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                sessionStatus = authenticated(),
                subscriptionStatusFlow = flowOf(pro()),
            )

            // When
            viewModel.onEvent(ContactSupportUiEvent.OnSendEmailClick)

            // Then
            assertEquals(
                listOf(
                    "contact_support_email_opened" to mapOf<String, Any>(
                        "is_logged_in" to true,
                        "is_pro" to true,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN the contact sheet WHEN copying support email THEN logs contact_support_email_copied`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                sessionStatus = SessionStatus.Initializing,
                subscriptionStatusFlow = emptyFlow(),
            )

            // When
            viewModel.onEvent(ContactSupportUiEvent.OnCopyEmailClick)

            // Then
            assertEquals(
                listOf("contact_support_email_copied" to emptyMap<String, Any>()),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a WhatsApp number WHEN tapping WhatsApp THEN opens the link of that number and state`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                sessionStatus = SessionStatus.NotAuthenticated(),
                subscriptionStatusFlow = flowOf(SubscriptionStatus.Free),
                whatsAppNumberFlow = flowOf(WHATSAPP_NUMBER),
            )

            // When
            viewModel.onEvent(ContactSupportUiEvent.OnWhatsAppClick)

            // Then
            assertEquals(listOf(WHATSAPP_NUMBER to viewModel.uiState.value), linkRequests)
            assertEquals(
                listOf<ContactSupportUiAction>(ContactSupportUiAction.OpenWhatsApp(WHATSAPP_LINK)),
                actions,
            )
        }

    @Test
    fun `GIVEN account and subscription loading WHEN tapping WhatsApp THEN logs event without params`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                sessionStatus = SessionStatus.Initializing,
                subscriptionStatusFlow = emptyFlow(),
                whatsAppNumberFlow = flowOf(WHATSAPP_NUMBER),
            )

            // When
            viewModel.onEvent(ContactSupportUiEvent.OnWhatsAppClick)

            // Then
            assertEquals(
                listOf("contact_support_whatsapp_opened" to emptyMap<String, Any>()),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN only the subscription loading WHEN tapping WhatsApp THEN logs is_logged_in alone`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                sessionStatus = SessionStatus.NotAuthenticated(),
                subscriptionStatusFlow = emptyFlow(),
                whatsAppNumberFlow = flowOf(WHATSAPP_NUMBER),
            )

            // When
            viewModel.onEvent(ContactSupportUiEvent.OnWhatsAppClick)

            // Then
            assertEquals(
                listOf(
                    "contact_support_whatsapp_opened" to mapOf<String, Any>(
                        "is_logged_in" to false,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN only the account loading WHEN tapping WhatsApp THEN logs is_pro alone`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            sessionStatus = SessionStatus.Initializing,
            subscriptionStatusFlow = flowOf(SubscriptionStatus.Free),
            whatsAppNumberFlow = flowOf(WHATSAPP_NUMBER),
        )

        // When
        viewModel.onEvent(ContactSupportUiEvent.OnWhatsAppClick)

        // Then
        assertEquals(
            listOf(
                "contact_support_whatsapp_opened" to mapOf<String, Any>(
                    "is_pro" to false,
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN a logged out free user WHEN tapping WhatsApp THEN logs is_logged_in and is_pro as false`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                sessionStatus = SessionStatus.NotAuthenticated(),
                subscriptionStatusFlow = flowOf(SubscriptionStatus.Free),
                whatsAppNumberFlow = flowOf(WHATSAPP_NUMBER),
            )

            // When
            viewModel.onEvent(ContactSupportUiEvent.OnWhatsAppClick)

            // Then
            assertEquals(
                listOf(
                    "contact_support_whatsapp_opened" to mapOf<String, Any>(
                        "is_logged_in" to false,
                        "is_pro" to false,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a logged in pro user WHEN tapping WhatsApp THEN logs is_logged_in and is_pro as true`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                sessionStatus = authenticated(),
                subscriptionStatusFlow = flowOf(pro()),
                whatsAppNumberFlow = flowOf(WHATSAPP_NUMBER),
            )

            // When
            viewModel.onEvent(ContactSupportUiEvent.OnWhatsAppClick)

            // Then
            assertEquals(
                listOf(
                    "contact_support_whatsapp_opened" to mapOf<String, Any>(
                        "is_logged_in" to true,
                        "is_pro" to true,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a WhatsApp number that went away WHEN tapping WhatsApp THEN opens the email`() =
        runTest(testDispatcher) {
            // Given
            val whatsAppNumberFlow = MutableStateFlow<String?>(WHATSAPP_NUMBER)
            prepareScenario(
                sessionStatus = SessionStatus.NotAuthenticated(),
                subscriptionStatusFlow = flowOf(SubscriptionStatus.Free),
                whatsAppNumberFlow = whatsAppNumberFlow,
            )
            whatsAppNumberFlow.value = null

            // When
            viewModel.onEvent(ContactSupportUiEvent.OnWhatsAppClick)

            // Then
            assertEquals(
                listOf<ContactSupportUiAction>(ContactSupportUiAction.OpenLink("mailto:support@test.com")),
                actions,
            )
            assertEquals(listOf("contact_support_email_opened"), trackedEvents.map { (name, _) -> name })
        }

    @Test
    fun `GIVEN a WhatsApp number still unknown WHEN sending the support email THEN opens the email`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                sessionStatus = SessionStatus.NotAuthenticated(),
                subscriptionStatusFlow = flowOf(SubscriptionStatus.Free),
                whatsAppNumberFlow = emptyFlow(),
            )

            // When
            viewModel.onEvent(ContactSupportUiEvent.OnSendEmailClick)

            // Then
            assertEquals(
                listOf<ContactSupportUiAction>(ContactSupportUiAction.OpenLink("mailto:support@test.com")),
                actions,
            )
        }

    private fun pro(): SubscriptionStatus.Pro = SubscriptionStatus.Pro(
        planType = ProPlanType.UNKNOWN,
        productIdentifier = "unknown_product",
        purchaseTimestamp = null,
        expirationTimestamp = null,
        willRenew = true,
        store = PurchaseStore.PLAY_STORE,
        managementUrl = null,
        failedPayment = null,
    )

    private fun authenticated(): SessionStatus.Authenticated = SessionStatus.Authenticated(
        session = UserSession(
            accessToken = "",
            refreshToken = "",
            expiresIn = 0,
            tokenType = "",
            user = UserInfo(
                aud = "",
                id = "user-1",
                email = "user@test.com",
                userMetadata = buildJsonObject { put("name", "Test User") },
            ),
        ),
    )

    private fun TestScope.prepareScenario(
        sessionStatus: SessionStatus,
        subscriptionStatusFlow: Flow<SubscriptionStatus?>,
        whatsAppNumberFlow: Flow<String?> = flowOf(null),
    ) {
        val collected = mutableListOf<Pair<String, Map<String, Any>>>()
        trackedEvents = collected
        val requests = mutableListOf<Pair<String, ContactSupportUiState>>()
        linkRequests = requests
        viewModel = ContactSupportViewModel(
            uiStateFactory = ContactSupportUiStateFactory(
                getSubscriptionStatusFlow = { subscriptionStatusFlow },
                getAppLanguageFlow = { flowOf(Language.ENGLISH) },
                sessionStatus = MutableStateFlow(sessionStatus),
                sessionUserMapper = SessionUserMapper(),
                observeSupportWhatsAppNumber = { whatsAppNumberFlow },
                platform = Platform.Android,
            ),
            mailtoFactory = FakeContactSupportMailtoFactory(),
            whatsAppLinkFactory = { number, state ->
                requests += number to state
                WHATSAPP_LINK
            },
            navigator = Navigator(),
            trackEvent = TrackEvent { name, params -> collected += name to params },
        )
        actions = mutableListOf<ContactSupportUiAction>().also { emitted ->
            backgroundScope.launch { viewModel.uiAction.collect(emitted::add) }
        }
    }

    private companion object {
        const val WHATSAPP_NUMBER = "5531900000000"
        const val WHATSAPP_LINK = "https://wa.me/5531900000000?text=message"
    }
}

private class FakeContactSupportMailtoFactory : ContactSupportMailtoFactory {
    override suspend fun create(state: ContactSupportUiState): String = "mailto:support@test.com"
}
