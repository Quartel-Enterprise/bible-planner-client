package com.quare.bibleplanner.android.navigation.root.scene

import com.quare.bibleplanner.android.designsystem.sheet.SheetForm
import com.quare.bibleplanner.core.model.route.getLandscapeDialogPane
import com.quare.bibleplanner.core.model.route.getLandscapeSideCardPane
import com.quare.bibleplanner.core.model.route.getSheetPane
import kotlin.test.Test
import kotlin.test.assertEquals

internal class SheetFormMapperTest {
    @Test
    fun `GIVEN a plain sheet WHEN mapping every window shape THEN is always a bottom sheet`() {
        // Given
        val metadata = getSheetPane()

        // When
        val forms = metadata.toForms()

        // Then
        assertEquals(
            SheetWindowShape.entries.associateWith { SheetForm.BOTTOM_SHEET },
            forms,
        )
    }

    @Test
    fun `GIVEN a sheet that asks for a dialog WHEN mapping every window shape THEN is one wherever it is wide`() {
        // Given
        val metadata = getSheetPane() + getLandscapeDialogPane()

        // When
        val forms = metadata.toForms()

        // Then
        assertEquals(
            mapOf(
                SheetWindowShape.PORTRAIT to SheetForm.BOTTOM_SHEET,
                SheetWindowShape.LANDSCAPE to SheetForm.DIALOG,
                SheetWindowShape.SHORT_LANDSCAPE to SheetForm.DIALOG,
                SheetWindowShape.TABLETOP to SheetForm.DIALOG,
            ),
            forms,
        )
    }

    @Test
    fun `GIVEN a sheet that asks for a side card WHEN mapping every window shape THEN is one only on a low window`() {
        // Given
        val metadata = getSheetPane() + getLandscapeSideCardPane()

        // When
        val forms = metadata.toForms()

        // Then
        assertEquals(
            mapOf(
                SheetWindowShape.PORTRAIT to SheetForm.BOTTOM_SHEET,
                SheetWindowShape.LANDSCAPE to SheetForm.DIALOG,
                SheetWindowShape.SHORT_LANDSCAPE to SheetForm.SIDE_CARD,
                SheetWindowShape.TABLETOP to SheetForm.TABLETOP_SHEET,
            ),
            forms,
        )
    }

    private fun Map<String, Any>.toForms(): Map<SheetWindowShape, SheetForm> =
        SheetWindowShape.entries.associateWith(::toSheetForm)
}
