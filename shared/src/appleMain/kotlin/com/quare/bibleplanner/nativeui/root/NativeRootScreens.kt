package com.quare.bibleplanner.nativeui.root

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.route.AnnotationsNavRoute
import com.quare.bibleplanner.core.model.route.BibleVersionSelectorRoute
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.model.route.ChapterListeningPlayerNavRoute
import com.quare.bibleplanner.core.model.route.ChapterStudyNavRoute
import com.quare.bibleplanner.core.model.route.ChatNavRoute
import com.quare.bibleplanner.core.model.route.ContactSupportNavRoute
import com.quare.bibleplanner.core.model.route.CropPhotoNavRoute
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.DayStudyNavRoute
import com.quare.bibleplanner.core.model.route.EpisodePlayerNavRoute
import com.quare.bibleplanner.core.model.route.EpisodeSeriesNavRoute
import com.quare.bibleplanner.core.model.route.LegalDocumentNavRoute
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.model.route.ReleaseNotesNavRoute
import com.quare.bibleplanner.core.model.route.VerseSelectionNavRoute
import com.quare.bibleplanner.core.model.route.WideDialogNavRoute
import com.quare.bibleplanner.nativeui.NativeHeightHost
import com.quare.bibleplanner.nativeui.NativeScreen
import com.quare.bibleplanner.nativeui.NativeScreenFactory
import com.quare.bibleplanner.nativeui.NativeSheetEntries

/*
 * Why: the SwiftUI root builds each route's screen from the NativeScreenFactory functions. A screen with a bar at
 * its bottom (the reader's, the chat's composer) reports its height through onBottomOverlayHeightChange, so the root
 * keeps its snackbar above it.
 */
internal class NativeRootScreens(
    private val screenFactory: NativeScreenFactory,
) {
    private val sheetEntries = NativeSheetEntries(screenFactory)

    /*
     * Why: the listening player presents its own sheet, so it is an overlay too, though not a NativeSheetScreen. So is a
     * WideDialogNavRoute (the day, the Bible versions) on a large window, a dialog over the screen below it. Contact
     * support is drawn that way here only: Android and the web never show it as a page, so its route has no such mark.
     */
    fun isOverlay(
        route: NavKey,
        fitsWideDialog: Boolean,
    ): Boolean = route is ChapterListeningPlayerNavRoute ||
        (fitsWideDialog && (route is WideDialogNavRoute || route is ContactSupportNavRoute)) ||
        sheetEntries.hasSheet(route)

    // Why: the player presents from its own view, which UIKit refuses while a sheet below it is still presented.
    fun isHidingOverlaysBelow(route: NavKey): Boolean = route is ChapterListeningPlayerNavRoute

    fun create(
        route: NavKey,
        isWide: Boolean,
        onPanelHeightChange: (Double) -> Unit,
        onBottomOverlayHeightChange: (Double) -> Unit,
    ): NativeScreen? = when (route) {
        is DayNavRoute -> screenFactory.createDayScreen(route)

        is PaywallNavRoute -> screenFactory.createPaywallScreen(route)

        is ReadNavRoute -> screenFactory.createReadScreen(
            route = route,
            host = NativeHeightHost(onHeightReported = onBottomOverlayHeightChange),
        )

        is ChapterListeningPlayerNavRoute -> screenFactory.createListeningPlayerScreen()

        VerseSelectionNavRoute -> screenFactory.createVerseSelectionScreen(
            NativeHeightHost(onHeightReported = onPanelHeightChange),
        )

        is BookDetailsNavRoute -> screenFactory.createBookDetailsScreen(route)

        is EpisodeSeriesNavRoute -> screenFactory.createEpisodeSeriesScreen(route)

        is EpisodePlayerNavRoute -> screenFactory.createEpisodePlayerScreen(route)

        is AnnotationsNavRoute -> screenFactory.createAnnotationsScreen()

        is ChapterStudyNavRoute -> screenFactory.createChapterStudyScreen(
            route = route,
            isWide = isWide,
        )

        is DayStudyNavRoute -> screenFactory.createDayStudyScreen(route)

        is ChatNavRoute -> screenFactory.createChatScreen(
            route = route,
            host = NativeHeightHost(onHeightReported = onBottomOverlayHeightChange),
        )

        is CropPhotoNavRoute -> screenFactory.createCropPhotoScreen(route)

        is ReleaseNotesNavRoute -> screenFactory.createReleaseNotesScreen()

        is LegalDocumentNavRoute -> screenFactory.createLegalDocumentScreen(route)

        BibleVersionSelectorRoute -> screenFactory.createBibleVersionScreen()

        ContactSupportNavRoute -> screenFactory.createContactSupportScreen()

        else -> sheetEntries.createSheetOrNull(route)
    }
}
