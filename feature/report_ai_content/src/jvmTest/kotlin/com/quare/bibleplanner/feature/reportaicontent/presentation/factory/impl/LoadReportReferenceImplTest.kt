package com.quare.bibleplanner.feature.reportaicontent.presentation.factory.impl

import kotlinx.coroutines.test.runTest
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class LoadReportReferenceImplTest {
    private val originalLocale: Locale = Locale.getDefault()
    private lateinit var loadReference: LoadReportReferenceImpl

    @AfterTest
    fun tearDown() {
        Locale.setDefault(originalLocale)
    }

    @Test
    fun `GIVEN a reading WHEN loading the place THEN returns it as it is`() = runTest {
        // Given
        prepareScenario(languageTag = "en-US")

        // When
        val reference = loadReference("Genesis 1-3")

        // Then
        assertEquals("Genesis 1-3", reference)
    }

    @Test
    fun `GIVEN no reading in English WHEN loading the place THEN says so`() = runTest {
        // Given
        prepareScenario(languageTag = "en-US")

        // When
        val reference = loadReference(null)

        // Then
        assertEquals("no reading", reference)
    }

    @Test
    fun `GIVEN no reading in pt-BR WHEN loading the place THEN says so in pt-BR`() = runTest {
        // Given
        prepareScenario(languageTag = "pt-BR")

        // When
        val reference = loadReference(null)

        // Then
        assertEquals("sem leitura", reference)
    }

    @Test
    fun `GIVEN a blank reading WHEN loading the place THEN says there is no reading`() = runTest {
        // Given
        prepareScenario(languageTag = "en-US")

        // When
        val reference = loadReference(" ")

        // Then
        assertEquals("no reading", reference)
    }

    private fun prepareScenario(languageTag: String) {
        Locale.setDefault(Locale.forLanguageTag(languageTag))
        loadReference = LoadReportReferenceImpl()
    }
}
