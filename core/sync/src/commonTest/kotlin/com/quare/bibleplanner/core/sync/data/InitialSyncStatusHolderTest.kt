package com.quare.bibleplanner.core.sync.data

import com.quare.bibleplanner.core.sync.domain.model.InitialSyncStatus
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class InitialSyncStatusHolderTest {
    private lateinit var holder: InitialSyncStatusHolder

    @BeforeTest
    fun setUp() {
        holder = InitialSyncStatusHolder()
    }

    @Test
    fun `GIVEN a new holder WHEN observing THEN the status is idle`() {
        // When
        val status = holder().value

        // Then
        assertEquals(
            expected = InitialSyncStatus.IDLE,
            actual = status,
        )
    }

    @Test
    fun `GIVEN a new holder WHEN updating the status THEN observers see the new status`() {
        // Given
        val newStatus = InitialSyncStatus.BRINGING_DATA

        // When
        holder.update(newStatus)

        // Then
        assertEquals(
            expected = newStatus,
            actual = holder().value,
        )
    }
}
