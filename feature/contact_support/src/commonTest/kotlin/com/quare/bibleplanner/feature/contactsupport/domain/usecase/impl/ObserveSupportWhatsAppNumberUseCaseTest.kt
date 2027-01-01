package com.quare.bibleplanner.feature.contactsupport.domain.usecase.impl

import com.quare.bibleplanner.core.remoteconfig.domain.usecase.base.ObserveStringRemoteConfig
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveSupportWhatsAppNumberUseCaseTest {
    private lateinit var useCase: ObserveSupportWhatsAppNumberUseCase
    private lateinit var remoteStrings: MutableStateFlow<Map<String, String>>
    private lateinit var language: MutableStateFlow<Language>

    @Test
    fun `GIVEN the app in Brazilian Portuguese and a number WHEN observing THEN offers the number`() = runTest {
        // Given
        prepareScenario()

        // When
        val number = useCase().first()

        // Then
        assertEquals(DIGITS, number)
    }

    @Test
    fun `GIVEN a number as people write it WHEN observing THEN keeps only its digits`() = runTest {
        // Given
        prepareScenario(remoteNumber = "+55 (31) 90000-0000")

        // When
        val number = useCase().first()

        // Then
        assertEquals(DIGITS, number)
    }

    @Test
    fun `GIVEN a number with the international call prefix WHEN observing THEN drops the prefix`() = runTest {
        // Given
        prepareScenario(remoteNumber = "0055 31 90000-0000")

        // When
        val number = useCase().first()

        // Then
        assertEquals(DIGITS, number)
    }

    @Test
    fun `GIVEN the app in English WHEN observing THEN offers no number`() = runTest {
        // Given
        prepareScenario(appLanguage = Language.ENGLISH)

        // When
        val number = useCase().first()

        // Then
        assertNull(number)
    }

    @Test
    fun `GIVEN the app in Spanish WHEN observing THEN offers no number`() = runTest {
        // Given
        prepareScenario(appLanguage = Language.SPANISH)

        // When
        val number = useCase().first()

        // Then
        assertNull(number)
    }

    @Test
    fun `GIVEN no number in Remote Config WHEN observing THEN offers no number`() = runTest {
        // Given
        prepareScenario(remoteNumber = null)

        // When
        val number = useCase().first()

        // Then
        assertNull(number)
    }

    @Test
    fun `GIVEN an empty number WHEN observing THEN offers no number`() = runTest {
        // Given
        prepareScenario(remoteNumber = "")

        // When
        val number = useCase().first()

        // Then
        assertNull(number)
    }

    @Test
    fun `GIVEN a blank number WHEN observing THEN offers no number`() = runTest {
        // Given
        prepareScenario(remoteNumber = "  ")

        // When
        val number = useCase().first()

        // Then
        assertNull(number)
    }

    @Test
    fun `GIVEN an observer in English WHEN the app turns to Brazilian Portuguese THEN emits the number`() = runTest {
        // Given
        prepareScenario(appLanguage = Language.ENGLISH)
        val numbers = observeNumbers()

        // When
        language.value = Language.PORTUGUESE_BRAZIL
        runCurrent()

        // Then
        assertEquals(listOf(null, DIGITS), numbers)
    }

    @Test
    fun `GIVEN an observer in Brazilian Portuguese WHEN the app turns to Spanish THEN emits no number`() = runTest {
        // Given
        prepareScenario()
        val numbers = observeNumbers()

        // When
        language.value = Language.SPANISH
        runCurrent()

        // Then
        assertEquals(listOf(DIGITS, null), numbers)
    }

    @Test
    fun `GIVEN an observer without a number WHEN Remote Config gains one THEN emits it`() = runTest {
        // Given
        prepareScenario(remoteNumber = null)
        val numbers = observeNumbers()

        // When
        remoteStrings.value = mapOf(NUMBER_KEY to DIGITS)
        runCurrent()

        // Then
        assertEquals(listOf(null, DIGITS), numbers)
    }

    @Test
    fun `GIVEN an observer of a number WHEN Remote Config empties it THEN emits no number`() = runTest {
        // Given
        prepareScenario()
        val numbers = observeNumbers()

        // When
        remoteStrings.value = mapOf(NUMBER_KEY to "")
        runCurrent()

        // Then
        assertEquals(listOf(DIGITS, null), numbers)
    }

    private fun TestScope.observeNumbers(): List<String?> {
        val numbers = mutableListOf<String?>()
        backgroundScope.launch { useCase().collect(numbers::add) }
        runCurrent()
        return numbers
    }

    private fun prepareScenario(
        remoteNumber: String? = DIGITS,
        appLanguage: Language = Language.PORTUGUESE_BRAZIL,
    ) {
        remoteStrings = MutableStateFlow(remoteNumber?.let { mapOf(NUMBER_KEY to it) }.orEmpty())
        language = MutableStateFlow(appLanguage)
        useCase = ObserveSupportWhatsAppNumberUseCase(
            observeStringRemoteConfig = RemoteStrings(remoteStrings),
            getAppLanguageFlow = { language },
        )
    }

    private companion object {
        const val NUMBER_KEY = "support_whatsapp_number"
        const val DIGITS = "5531900000000"
    }
}

private class RemoteStrings(
    private val values: Flow<Map<String, String>>,
) : ObserveStringRemoteConfig {
    override fun invoke(
        key: String,
        default: String,
    ): Flow<String> = values.map { it[key] ?: default }
}
