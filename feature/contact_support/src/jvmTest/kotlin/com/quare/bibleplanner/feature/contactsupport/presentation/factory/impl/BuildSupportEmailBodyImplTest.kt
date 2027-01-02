package com.quare.bibleplanner.feature.contactsupport.presentation.factory.impl

import bibleplanner.feature.contact_support.generated.strings.BundledStrings
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.user.domain.model.UserModel
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.contactsupport.domain.model.SupportAccountStatusModel
import com.quare.bibleplanner.feature.contactsupport.presentation.model.ContactSupportUiState
import kotlinx.coroutines.test.runTest
import software.quare.loadable.Loadable
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class BuildSupportEmailBodyImplTest {
    private val originalLocale: Locale = Locale.getDefault()
    private lateinit var buildSupportEmailBody: BuildSupportEmailBodyImpl

    @AfterTest
    fun tearDown() {
        Locale.setDefault(originalLocale)
    }

    @Test
    fun `GIVEN a logged-in pro user WHEN building the body THEN interpolates every diagnostics line`() = runTest {
        // Given
        prepareScenario()
        val state = ContactSupportUiState(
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
            subscriptionStatus = Loadable.Loaded(
                SubscriptionStatus.Pro(
                    planType = ProPlanType.MONTHLY,
                    productIdentifier = "bibleplanner.premium:bibleplanner-premium-month",
                    purchaseTimestamp = null,
                    expirationTimestamp = null,
                    willRenew = true,
                    store = PurchaseStore.PLAY_STORE,
                    managementUrl = null,
                    failedPayment = null,
                ),
            ),
            selectedLanguage = Loadable.Loaded(Language.ENGLISH),
            appVersion = "1.19.1",
            platform = Platform.Android,
            whatsAppNumber = null,
        )

        // When
        val body = buildSupportEmailBody(state)

        // Then
        val expected = buildString {
            appendLine()
            appendLine()
            appendLine("---")
            appendLine("${BundledStrings.diagnostics_app_version_label.read()}: 1.19.1")
            appendLine(
                "${BundledStrings.diagnostics_platform_label.read()}: ${BundledStrings.platform_android.read()}",
            )
            appendLine(
                "${BundledStrings.diagnostics_language_label.read()}: " +
                    BundledStrings.diagnostics_language_english.read(),
            )
            appendLine("${BundledStrings.diagnostics_account_label.read()}: ana@example.com")
            append(
                "${BundledStrings.diagnostics_subscription_label.read()}: " +
                    BundledStrings.diagnostics_subscription_pro.read(),
            )
        }
        assertEquals(expected, body)
    }

    @Test
    fun `GIVEN a logged-out free user with a loading language WHEN building the body THEN falls back gracefully`() =
        runTest {
            // Given
            prepareScenario()
            val state = ContactSupportUiState(
                accountStatusModel = SupportAccountStatusModel.LoggedOut,
                subscriptionStatus = Loadable.Loaded(SubscriptionStatus.Free),
                selectedLanguage = Loadable.Loading,
                appVersion = "1.0.0",
                platform = Platform.Ios,
                whatsAppNumber = null,
            )

            // When
            val body = buildSupportEmailBody(state)

            // Then
            val expected = buildString {
                appendLine()
                appendLine()
                appendLine("---")
                appendLine("${BundledStrings.diagnostics_app_version_label.read()}: 1.0.0")
                appendLine(
                    "${BundledStrings.diagnostics_platform_label.read()}: ${BundledStrings.platform_ios.read()}",
                )
                appendLine("${BundledStrings.diagnostics_language_label.read()}: ")
                appendLine(
                    "${BundledStrings.diagnostics_account_label.read()}: " +
                        BundledStrings.diagnostics_account_not_connected.read(),
                )
                append(
                    "${BundledStrings.diagnostics_subscription_label.read()}: " +
                        BundledStrings.diagnostics_subscription_free.read(),
                )
            }
            assertEquals(expected, body)
        }

    @Test
    fun `GIVEN a Spanish app on Windows WHEN building the body THEN writes the diagnostics in Spanish`() = runTest {
        // Given
        Locale.setDefault(Locale.forLanguageTag("es"))
        prepareScenario()
        val state = ContactSupportUiState(
            accountStatusModel = SupportAccountStatusModel.LoggedOut,
            subscriptionStatus = Loadable.Loaded(SubscriptionStatus.Free),
            selectedLanguage = Loadable.Loaded(Language.SPANISH),
            appVersion = "2.0.0",
            platform = Platform.Desktop.Windows,
            whatsAppNumber = null,
        )

        // When
        val body = buildSupportEmailBody(state)

        // Then
        val expected = buildString {
            appendLine()
            appendLine()
            appendLine("---")
            appendLine("Versión de la app: 2.0.0")
            appendLine("Plataforma: Windows")
            appendLine("Idioma: Español")
            appendLine("Cuenta: No conectada")
            append("Suscripción: Gratuita")
        }
        assertEquals(expected, body)
    }

    @Test
    fun `GIVEN a pt-BR app on the web WHEN building the body THEN writes the diagnostics in pt-BR`() = runTest {
        // Given
        Locale.setDefault(Locale.forLanguageTag("pt-BR"))
        prepareScenario()
        val state = ContactSupportUiState(
            accountStatusModel = SupportAccountStatusModel.LoggedOut,
            subscriptionStatus = Loadable.Loaded(SubscriptionStatus.Free),
            selectedLanguage = Loadable.Loaded(Language.PORTUGUESE_BRAZIL),
            appVersion = "2.0.0",
            platform = Platform.Web,
            whatsAppNumber = null,
        )

        // When
        val body = buildSupportEmailBody(state)

        // Then
        val expected = buildString {
            appendLine()
            appendLine()
            appendLine("---")
            appendLine("Versão do app: 2.0.0")
            appendLine("Plataforma: Web")
            appendLine("Idioma: Português (Brasil)")
            appendLine("Conta: Não conectada")
            append("Assinatura: Gratuita")
        }
        assertEquals(expected, body)
    }

    @Test
    fun `GIVEN an English app with Spanish selected WHEN building the body THEN names Spanish in English`() = runTest {
        // Given
        Locale.setDefault(Locale.forLanguageTag("en-US"))
        prepareScenario()
        val state = ContactSupportUiState(
            accountStatusModel = SupportAccountStatusModel.LoggedOut,
            subscriptionStatus = Loadable.Loading,
            selectedLanguage = Loadable.Loaded(Language.SPANISH),
            appVersion = "2.0.0",
            platform = Platform.Desktop.MacOs,
            whatsAppNumber = null,
        )

        // When
        val body = buildSupportEmailBody(state)

        // Then
        val expected = buildString {
            appendLine()
            appendLine()
            appendLine("---")
            appendLine("App version: 2.0.0")
            appendLine("Platform: macOS")
            appendLine("Language: Spanish")
            appendLine("Account: Not connected")
            append("Subscription: ")
        }
        assertEquals(expected, body)
    }

    private fun prepareScenario() {
        buildSupportEmailBody = BuildSupportEmailBodyImpl()
    }
}
