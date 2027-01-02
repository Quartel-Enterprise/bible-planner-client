package com.quare.bibleplanner.feature.contactsupport.presentation.model

import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.utils.locale.BundledString
import com.quare.bibleplanner.core.utils.locale.Language
import kotlin.test.Test
import kotlin.test.assertEquals

internal class SupportDiagnosticsMapperTest {
    @Test
    fun `GIVEN Android WHEN mapping the platform THEN returns the Android name in every language`() {
        // Given
        val platform = Platform.Android

        // When
        val texts = platform.toBundledString().inEveryLanguage()

        // Then
        assertEquals(listOf("Android", "Android", "Android"), texts)
    }

    @Test
    fun `GIVEN iOS WHEN mapping the platform THEN returns the iOS name in every language`() {
        // Given
        val platform = Platform.Ios

        // When
        val texts = platform.toBundledString().inEveryLanguage()

        // Then
        assertEquals(listOf("iOS", "iOS", "iOS"), texts)
    }

    @Test
    fun `GIVEN Windows WHEN mapping the platform THEN returns the Windows name in every language`() {
        // Given
        val platform = Platform.Desktop.Windows

        // When
        val texts = platform.toBundledString().inEveryLanguage()

        // Then
        assertEquals(listOf("Windows", "Windows", "Windows"), texts)
    }

    @Test
    fun `GIVEN a Mac WHEN mapping the platform THEN returns the macOS name in every language`() {
        // Given
        val platform = Platform.Desktop.MacOs

        // When
        val texts = platform.toBundledString().inEveryLanguage()

        // Then
        assertEquals(listOf("macOS", "macOS", "macOS"), texts)
    }

    @Test
    fun `GIVEN Linux WHEN mapping the platform THEN returns the desktop name in every language`() {
        // Given
        val platform = Platform.Desktop.Linux

        // When
        val texts = platform.toBundledString().inEveryLanguage()

        // Then
        assertEquals(listOf("Desktop", "Desktop", "Escritorio"), texts)
    }

    @Test
    fun `GIVEN Web WHEN mapping the platform THEN returns the web name in every language`() {
        // Given
        val platform = Platform.Web

        // When
        val texts = platform.toBundledString().inEveryLanguage()

        // Then
        assertEquals(listOf("Web", "Web", "Web"), texts)
    }

    @Test
    fun `GIVEN a free subscription WHEN mapping it THEN returns the free label in every language`() {
        // Given
        val subscriptionStatus = SubscriptionStatus.Free

        // When
        val texts = subscriptionStatus.toBundledString().inEveryLanguage()

        // Then
        assertEquals(listOf("Free", "Gratuita", "Gratuita"), texts)
    }

    @Test
    fun `GIVEN a pro subscription WHEN mapping it THEN returns the pro label in every language`() {
        // Given
        val subscriptionStatus = SubscriptionStatus.Pro(
            planType = ProPlanType.ANNUAL,
            productIdentifier = "bibleplanner.premium:bibleplanner-premium-year",
            purchaseTimestamp = null,
            expirationTimestamp = null,
            willRenew = false,
            store = PurchaseStore.APP_STORE,
            managementUrl = null,
            failedPayment = null,
        )

        // When
        val texts = subscriptionStatus.toBundledString().inEveryLanguage()

        // Then
        assertEquals(listOf("Pro", "Pro", "Pro"), texts)
    }

    @Test
    fun `GIVEN English WHEN mapping the language THEN returns the English name in every language`() {
        // Given
        val language = Language.ENGLISH

        // When
        val texts = language.toBundledString().inEveryLanguage()

        // Then
        assertEquals(listOf("English", "Inglês", "Inglés"), texts)
    }

    @Test
    fun `GIVEN Brazilian Portuguese WHEN mapping the language THEN returns its name in every language`() {
        // Given
        val language = Language.PORTUGUESE_BRAZIL

        // When
        val texts = language.toBundledString().inEveryLanguage()

        // Then
        assertEquals(listOf("Portuguese (Brazil)", "Português (Brasil)", "Portugués (Brasil)"), texts)
    }

    @Test
    fun `GIVEN Spanish WHEN mapping the language THEN returns the Spanish name in every language`() {
        // Given
        val language = Language.SPANISH

        // When
        val texts = language.toBundledString().inEveryLanguage()

        // Then
        assertEquals(listOf("Spanish", "Espanhol", "Español"), texts)
    }

    private fun BundledString.inEveryLanguage(): List<String> = listOf(
        get(Language.ENGLISH),
        get(Language.PORTUGUESE_BRAZIL),
        get(Language.SPANISH),
    )
}
