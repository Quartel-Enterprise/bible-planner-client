package com.quare.bibleplanner.feature.contactsupport.presentation.factory.impl

import bibleplanner.feature.contact_support.generated.resources.Res
import bibleplanner.feature.contact_support.generated.resources.diagnostics_account_label
import bibleplanner.feature.contact_support.generated.resources.diagnostics_account_not_connected
import bibleplanner.feature.contact_support.generated.resources.diagnostics_app_version_label
import bibleplanner.feature.contact_support.generated.resources.diagnostics_language_english
import bibleplanner.feature.contact_support.generated.resources.diagnostics_language_label
import bibleplanner.feature.contact_support.generated.resources.diagnostics_platform_label
import bibleplanner.feature.contact_support.generated.resources.diagnostics_subscription_free
import bibleplanner.feature.contact_support.generated.resources.diagnostics_subscription_label
import bibleplanner.feature.contact_support.generated.resources.diagnostics_subscription_pro
import bibleplanner.feature.contact_support.generated.resources.platform_android
import bibleplanner.feature.contact_support.generated.resources.platform_ios
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.user.domain.model.UserModel
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.contactsupport.domain.model.SupportAccountStatusModel
import com.quare.bibleplanner.feature.contactsupport.presentation.model.ContactSupportUiState
import kotlinx.coroutines.test.runTest
import org.jetbrains.compose.resources.getString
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
                    purchaseDate = null,
                    expirationDate = null,
                    willRenew = true,
                    store = PurchaseStore.PLAY_STORE,
                    managementUrl = null,
                ),
            ),
            selectedLanguage = Loadable.Loaded(Language.ENGLISH),
            appVersion = "1.19.1",
            platform = Platform.Android,
        )

        // When
        val body = buildSupportEmailBody(state)

        // Then
        val expected = buildString {
            appendLine()
            appendLine()
            appendLine("---")
            appendLine("${getString(Res.string.diagnostics_app_version_label)}: 1.19.1")
            appendLine(
                "${getString(Res.string.diagnostics_platform_label)}: ${getString(Res.string.platform_android)}",
            )
            appendLine(
                "${getString(Res.string.diagnostics_language_label)}: " +
                    getString(Res.string.diagnostics_language_english),
            )
            appendLine("${getString(Res.string.diagnostics_account_label)}: ana@example.com")
            append(
                "${getString(Res.string.diagnostics_subscription_label)}: " +
                    getString(Res.string.diagnostics_subscription_pro),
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
            )

            // When
            val body = buildSupportEmailBody(state)

            // Then
            val expected = buildString {
                appendLine()
                appendLine()
                appendLine("---")
                appendLine("${getString(Res.string.diagnostics_app_version_label)}: 1.0.0")
                appendLine(
                    "${getString(Res.string.diagnostics_platform_label)}: ${getString(Res.string.platform_ios)}",
                )
                appendLine("${getString(Res.string.diagnostics_language_label)}: ")
                appendLine(
                    "${getString(Res.string.diagnostics_account_label)}: " +
                        getString(Res.string.diagnostics_account_not_connected),
                )
                append(
                    "${getString(Res.string.diagnostics_subscription_label)}: " +
                        getString(Res.string.diagnostics_subscription_free),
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
        )

        // When
        val body = buildSupportEmailBody(state)

        // Then
        val expected = buildString {
            appendLine()
            appendLine()
            appendLine("---")
            appendLine("Versión de la app: 2.0.0")
            appendLine("Plataforma: Escritorio")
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
        )

        // When
        val body = buildSupportEmailBody(state)

        // Then
        val expected = buildString {
            appendLine()
            appendLine()
            appendLine("---")
            appendLine("App version: 2.0.0")
            appendLine("Platform: Desktop")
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
