package com.quare.bibleplanner.core.readingreminder.domain.usecase.impl

import androidx.datastore.preferences.core.emptyPreferences
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import com.quare.bibleplanner.core.readingreminder.data.repository.ReadingReminderOfferRepositoryImpl
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class SettleReadingReminderOfferUseCaseTest {
    private val writeDuration = 10.milliseconds
    private lateinit var repository: ReadingReminderOfferRepositoryImpl
    private lateinit var settleOffer: SettleReadingReminderOfferUseCase

    @Test
    fun `GIVEN an offer not answered WHEN settling it THEN stores the answer`() = runTest {
        // When
        settleOffer()

        // Then
        assertTrue(repository.isAnswered())
    }

    @Test
    fun `GIVEN an answer still being saved WHEN the caller is cancelled THEN stores it anyway`() = runTest {
        // Given
        val closingSheet = launch { settleOffer() }
        runCurrent()

        // When
        closingSheet.cancelAndJoin()

        // Then
        assertTrue(repository.isAnswered())
    }

    @Test
    fun `GIVEN a caller already cancelled WHEN settling the offer THEN stores the answer anyway`() = runTest {
        // Given
        val closedSheet = launch {
            try {
                awaitCancellation()
            } finally {
                settleOffer()
            }
        }
        runCurrent()

        // When
        closedSheet.cancelAndJoin()

        // Then
        assertTrue(repository.isAnswered())
    }

    @BeforeTest
    fun setUp() {
        // Takes a while to write, as the disk of a phone does, so a caller can be cancelled halfway.
        val dataStore = FakePreferencesDataStore(
            initial = emptyPreferences(),
            beforeWrite = { delay(writeDuration) },
        )
        repository = ReadingReminderOfferRepositoryImpl(dataStore)
        settleOffer = SettleReadingReminderOfferUseCase(repository)
    }
}
