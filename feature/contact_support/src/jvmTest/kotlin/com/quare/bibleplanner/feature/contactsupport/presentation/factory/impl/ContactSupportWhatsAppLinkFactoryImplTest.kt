package com.quare.bibleplanner.feature.contactsupport.presentation.factory.impl

import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.user.domain.model.UserModel
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.contactsupport.domain.model.SupportAccountStatusModel
import com.quare.bibleplanner.feature.contactsupport.presentation.model.ContactSupportUiState
import kotlinx.coroutines.test.runTest
import software.quare.loadable.Loadable
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ContactSupportWhatsAppLinkFactoryImplTest {
    private val originalLocale: Locale = Locale.getDefault()
    private lateinit var linkFactory: ContactSupportWhatsAppLinkFactoryImpl

    @AfterTest
    fun tearDown() {
        Locale.setDefault(originalLocale)
    }

    @Test
    fun `GIVEN a message with accents and line breaks WHEN creating the link THEN percent-encodes it whole`() =
        runTest {
            // Given
            prepareScenario(localeTag = "pt-BR")

            // When
            val link = createLink(someState())

            // Then
            val expectedText = "Ol%C3%A1%21%20Preciso%20de%20ajuda%20com%20o%20Bible%20Planner.%0A%0A---%0A" +
                "Vers%C3%A3o%20do%20app%3A%202.0.0%0A" +
                "Plataforma%3A%20Android%0A" +
                "Idioma%3A%20Portugu%C3%AAs%20%28Brasil%29%0A" +
                "Assinatura%3A%20Gratuita"
            assertEquals("https://wa.me/5531900000000?text=$expectedText", link)
        }

    @Test
    fun `GIVEN a logged-in user WHEN creating the link THEN leaves out the account line and the email`() = runTest {
        // Given
        prepareScenario(localeTag = "pt-BR")
        val state = someState(
            accountStatusModel = SupportAccountStatusModel.LoggedIn(
                user = UserModel(
                    id = "user-1",
                    name = "Ana",
                    email = "ana@example.com",
                    photo = null,
                    provider = "google",
                    lastSignInAt = null,
                    createdAt = null,
                ),
            ),
        )

        // When
        val link = createLink(state)

        // Then
        val expected =
            """
            Olá! Preciso de ajuda com o Bible Planner.

            ---
            Versão do app: 2.0.0
            Plataforma: Android
            Idioma: Português (Brasil)
            Assinatura: Gratuita
            """.trimIndent()
        assertEquals(expected, link.decodeMessage())
    }

    @Test
    fun `GIVEN an app in English WHEN creating the link THEN greets and writes the diagnostics in English`() = runTest {
        // Given
        prepareScenario(localeTag = "en-US")
        val state = someState(selectedLanguage = Loadable.Loaded(Language.ENGLISH))

        // When
        val link = createLink(state)

        // Then
        val expected =
            """
            Hi! I need help with Bible Planner.

            ---
            App version: 2.0.0
            Platform: Android
            Language: English
            Subscription: Free
            """.trimIndent()
        assertEquals(expected, link.decodeMessage())
    }

    @Test
    fun `GIVEN the subscription still loading WHEN creating the link THEN leaves its value empty`() = runTest {
        // Given
        prepareScenario(localeTag = "pt-BR")
        val state = someState(subscriptionStatus = Loadable.Loading)

        // When
        val link = createLink(state)

        // Then
        assertEquals("Assinatura: ", link.decodeMessage().lines().last())
    }

    private suspend fun createLink(state: ContactSupportUiState): String = linkFactory.create(
        number = "5531900000000",
        state = state,
    )

    private fun String.decodeMessage(): String = URLDecoder.decode(substringAfter("?text="), Charsets.UTF_8)

    private fun someState(
        accountStatusModel: SupportAccountStatusModel = SupportAccountStatusModel.LoggedOut,
        subscriptionStatus: Loadable<SubscriptionStatus?> = Loadable.Loaded(SubscriptionStatus.Free),
        selectedLanguage: Loadable<Language> = Loadable.Loaded(Language.PORTUGUESE_BRAZIL),
    ): ContactSupportUiState = ContactSupportUiState(
        accountStatusModel = accountStatusModel,
        subscriptionStatus = subscriptionStatus,
        selectedLanguage = selectedLanguage,
        appVersion = "2.0.0",
        platform = Platform.Android,
        whatsAppNumber = "5531900000000",
    )

    private fun prepareScenario(localeTag: String) {
        Locale.setDefault(Locale.forLanguageTag(localeTag))
        linkFactory = ContactSupportWhatsAppLinkFactoryImpl(
            encodeMailtoComponent = { value -> URLEncoder.encode(value, Charsets.UTF_8).replace("+", "%20") },
        )
    }
}
