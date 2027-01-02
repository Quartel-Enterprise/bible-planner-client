package com.quare.bibleplanner.feature.bibleversion.domain.usecase

import com.quare.bibleplanner.core.books.domain.BibleVersionDownloadNotifier
import com.quare.bibleplanner.core.books.testing.FakeBibleDownloadFailureRepository
import com.quare.bibleplanner.core.books.testing.FakeDeletedVersionRepository
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatus
import com.quare.bibleplanner.core.provider.room.testing.ThrowingVerseDao
import com.quare.bibleplanner.feature.bibleversion.fake.ThrowingBibleVersionDao
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class DeleteBibleVersionDownloadUseCaseTest {
    private val versionId = "acf"
    private lateinit var useCase: DeleteBibleVersionDownloadUseCase
    private lateinit var calls: MutableList<String>
    private val failureRepository = FakeBibleDownloadFailureRepository()
    private lateinit var deletedVersionRepository: FakeDeletedVersionRepository

    @BeforeTest
    fun setUp() {
        calls = mutableListOf()
        deletedVersionRepository = FakeDeletedVersionRepository(hasDeletedVersion = false)
        useCase = DeleteBibleVersionDownloadUseCase(
            bibleVersionDao = RecordingBibleVersionDao(calls),
            verseDao = RecordingVerseDao(calls),
            notifier = RecordingNotifier(calls),
            deletedVersionRepository = deletedVersionRepository,
            failureRepository = failureRepository,
        )
    }

    @Test
    fun `GIVEN an ongoing download WHEN deleting THEN dismisses its notification`() = runTest {
        // When
        useCase(versionId)

        // Then
        assertEquals("dismiss $versionId", calls.first())
    }

    @Test
    fun `GIVEN an ongoing download WHEN deleting THEN marks it as not started before wiping its verses`() = runTest {
        // When
        useCase(versionId)

        // Then
        assertEquals(
            listOf(
                "status $versionId ${DownloadStatus.NOT_STARTED}",
                "deleteVerseTexts $versionId",
            ),
            calls.drop(1),
        )
    }

    @Test
    fun `GIVEN a failed download WHEN deleting it THEN forgets the failure`() = runTest {
        // Given
        failureRepository.record(
            versionId = versionId,
            failure = IllegalStateException("504"),
        )

        // When
        useCase(versionId)

        // Then
        assertEquals(emptyMap(), failureRepository.failures.value)
    }

    @Test
    fun `GIVEN a downloaded version WHEN deleting THEN remembers that one was deleted`() = runTest {
        // When
        useCase(versionId)

        // Then
        assertTrue(deletedVersionRepository.hasDeletedVersion.value)
    }
}

private class RecordingBibleVersionDao(
    private val calls: MutableList<String>,
) : ThrowingBibleVersionDao() {
    override suspend fun updateStatus(
        id: String,
        status: DownloadStatus,
    ) {
        calls += "status $id $status"
    }
}

private class RecordingVerseDao(
    private val calls: MutableList<String>,
) : ThrowingVerseDao() {
    override suspend fun deleteVerseTextsByVersion(versionId: String) {
        calls += "deleteVerseTexts $versionId"
    }
}

private class RecordingNotifier(
    private val calls: MutableList<String>,
) : BibleVersionDownloadNotifier {
    override suspend fun showProgress(
        versionId: String,
        versionName: String,
        progress: Float,
    ) {
        error("Unexpected call")
    }

    override suspend fun showComplete(
        versionId: String,
        versionName: String,
    ) {
        error("Unexpected call")
    }

    override suspend fun showPaused(
        versionId: String,
        versionName: String,
        progress: Float,
    ) {
        error("Unexpected call")
    }

    override suspend fun showError(
        versionId: String,
        versionName: String,
    ) {
        error("Unexpected call")
    }

    override suspend fun dismiss(versionId: String) {
        calls += "dismiss $versionId"
    }
}
