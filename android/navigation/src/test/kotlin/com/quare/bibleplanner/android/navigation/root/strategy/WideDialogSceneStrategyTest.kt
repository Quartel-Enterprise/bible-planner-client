package com.quare.bibleplanner.android.navigation.root.strategy

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategyScope
import com.quare.bibleplanner.android.navigation.root.scene.WideDialogScene
import com.quare.bibleplanner.core.model.route.BibleVersionSelectorRoute
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.model.route.ThemeNavRoute
import com.quare.bibleplanner.core.model.route.getSheetPane
import com.quare.bibleplanner.core.model.route.getWideDialogPane
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

internal class WideDialogSceneStrategyTest {
    private val homeEntry = entry(key = MainNavRoute)
    private val sheetEntry = entry(
        key = ThemeNavRoute,
        metadata = getSheetPane(),
    )
    private val dialogEntry = entry(
        key = BibleVersionSelectorRoute,
        metadata = getWideDialogPane(),
    )

    @Test
    fun `GIVEN a dialog opened from a sheet WHEN calculating THEN hides the sheet and goes back to it`() {
        // Given
        val entries = listOf(homeEntry, sheetEntry, dialogEntry)

        // When
        val scene = calculate(entries, isEnabled = true)

        // Then
        assertIs<WideDialogScene>(scene)
        assertEquals(listOf(homeEntry), scene.overlaidEntries)
        assertEquals(listOf(homeEntry, sheetEntry), scene.previousEntries)
    }

    @Test
    fun `GIVEN a narrow window WHEN calculating THEN leaves the entry a page`() {
        // Given
        val entries = listOf(homeEntry, dialogEntry)

        // When
        val scene = calculate(entries, isEnabled = false)

        // Then
        assertNull(scene)
    }

    private fun calculate(
        entries: List<NavEntry<NavKey>>,
        isEnabled: Boolean,
    ): Scene<NavKey>? = with(WideDialogSceneStrategy(isEnabled = isEnabled)) {
        SceneStrategyScope<NavKey>().calculateScene(entries)
    }

    private fun entry(
        key: NavKey,
        metadata: Map<String, Any> = emptyMap(),
    ): NavEntry<NavKey> = NavEntry(
        key = key,
        metadata = metadata,
        content = {},
    )
}
