package com.quare.bibleplanner.windows.bridge.screen.versions

import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import kotlin.test.Test
import kotlin.test.assertEquals

internal class MapDownloadStatusTest {
    @Test
    fun `GIVEN every status of a download WHEN mapping it THEN only one in progress has a progress`() {
        // Given
        val statuses = listOf(
            DownloadStatusModel.NotStarted,
            DownloadStatusModel.InProgress.Downloading(progress = 0.25f),
            DownloadStatusModel.InProgress.Paused(progress = 0.4275f),
            DownloadStatusModel.Downloaded,
        )

        // When
        val states = statuses.map { status -> status.toState() }

        // Then
        assertEquals(
            listOf(
                DownloadState(
                    status = DownloadStatus.NotStarted,
                    progress = 0f,
                    progressText = "",
                ),
                DownloadState(
                    status = DownloadStatus.Downloading,
                    progress = 0.25f,
                    progressText = "25",
                ),
                DownloadState(
                    status = DownloadStatus.Paused,
                    progress = 0.4275f,
                    progressText = "42.75",
                ),
                DownloadState(
                    status = DownloadStatus.Downloaded,
                    progress = 0f,
                    progressText = "",
                ),
            ),
            states,
        )
    }

    @Test
    fun `GIVEN a download that just started WHEN mapping it THEN its progress is written as zero`() {
        // Given
        val status = DownloadStatusModel.InProgress.Downloading(progress = 0f)

        // When
        val state = status.toState()

        // Then
        assertEquals("0", state.progressText)
    }
}
