package com.quare.bibleplanner.feature.read.presentation.shortcuts

import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.AnnotationsNavRoute
import com.quare.bibleplanner.core.model.route.BibleVersionSelectorRoute
import com.quare.bibleplanner.core.model.route.ReaderAppearanceNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.read.domain.model.ReaderFocusAid
import com.quare.bibleplanner.feature.read.domain.usecase.ObserveReaderSettings
import com.quare.bibleplanner.feature.read.domain.usecase.SetReaderFocusAid
import com.quare.bibleplanner.feature.read.domain.usecase.SetReaderRulerLines
import com.quare.bibleplanner.feature.read.domain.usecase.SetReaderVerticalReading
import com.quare.bibleplanner.feature.read.presentation.model.ReaderMoreOption
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class ReadShortcutsHandler(
    private val navigator: Navigator,
    private val observeReaderSettings: ObserveReaderSettings,
    private val setReaderFocusAid: SetReaderFocusAid,
    private val setReaderRulerLines: SetReaderRulerLines,
    private val setReaderVerticalReading: SetReaderVerticalReading,
    private val trackEvent: TrackEvent,
) {
    // Why: a shortcut reads the setting and then flips it, so two taps close together must not read the same value.
    private val toggleMutex = Mutex()

    /*
     * Why: the two reading modes are shortcuts to switches of the appearance sheet, so each flips what the settings
     * say now and is tracked as the same change, with the menu as its source.
     */
    suspend fun select(option: ReaderMoreOption) {
        trackEvent(
            name = AnalyticsEventNames.READER_MORE_OPTION_SELECTED,
            params = mapOf(AnalyticsParams.OPTION to option.key),
        )
        when (option) {
            ReaderMoreOption.APPEARANCE -> {
                trackEvent(
                    name = AnalyticsEventNames.READER_APPEARANCE_OPENED,
                    params = mapOf(AnalyticsParams.SOURCE to SOURCE_MORE_OPTIONS),
                )
                navigator.navigate(ReaderAppearanceNavRoute)
            }

            // Why: a chapter opened from the annotations has them under it, which navigate would leave hidden.
            ReaderMoreOption.ANNOTATIONS -> navigator.navigateOrPopTo(AnnotationsNavRoute)

            ReaderMoreOption.BIBLE_VERSIONS -> {
                trackEvent(
                    name = AnalyticsEventNames.BIBLE_VERSION_MANAGE_CLICKED,
                    params = mapOf(AnalyticsParams.SOURCE to SOURCE_MORE_OPTIONS),
                )
                navigator.navigate(BibleVersionSelectorRoute)
            }

            ReaderMoreOption.VERTICAL_READING -> toggleMutex.withLock { toggleVerticalReading() }

            ReaderMoreOption.READING_RULER -> toggleMutex.withLock { toggleRuler() }
        }
    }

    // Why: the band only shows while the ruler is on, so its close button always turns it off instead of flipping it.
    suspend fun dismissRuler() {
        setFocusAid(
            focusAid = ReaderFocusAid.NONE,
            source = SOURCE_RULER,
        )
    }

    /*
     * Why: the same change as the appearance sheet's "Band height" row, tracked with the ruler's own bar as its
     * source. It counts from the saved height, under the lock, so two taps close together move two lines, and a
     * step past either end saves and tracks nothing.
     */
    suspend fun stepRulerLines(delta: Int) {
        toggleMutex.withLock {
            val currentLines = observeReaderSettings().first().rulerLines
            val savedLines = setReaderRulerLines(currentLines + delta)
            if (savedLines != currentLines) {
                trackEvent(
                    name = AnalyticsEventNames.READER_RULER_HEIGHT_CHANGED,
                    params = mapOf(
                        AnalyticsParams.LINE_COUNT to savedLines,
                        AnalyticsParams.SOURCE to SOURCE_RULER,
                    ),
                )
            }
        }
    }

    private suspend fun toggleVerticalReading() {
        val isEnabled = !observeReaderSettings().first().isVerticalReadingEnabled
        setReaderVerticalReading(isEnabled)
        trackEvent(
            name = AnalyticsEventNames.READER_VERTICAL_READING_TOGGLED,
            params = mapOf(
                AnalyticsParams.IS_ENABLED to isEnabled,
                AnalyticsParams.SOURCE to SOURCE_MORE_OPTIONS,
            ),
        )
    }

    private suspend fun toggleRuler() {
        val isRulerEnabled = observeReaderSettings().first().isRulerEnabled
        setFocusAid(
            focusAid = if (isRulerEnabled) ReaderFocusAid.NONE else ReaderFocusAid.RULER,
            source = SOURCE_MORE_OPTIONS,
        )
    }

    private suspend fun setFocusAid(
        focusAid: ReaderFocusAid,
        source: String,
    ) {
        setReaderFocusAid(focusAid)
        trackEvent(
            name = AnalyticsEventNames.READER_FOCUS_AID_CHANGED,
            params = mapOf(
                AnalyticsParams.FOCUS_AID to focusAid.name.lowercase(),
                AnalyticsParams.SOURCE to source,
            ),
        )
    }

    private companion object {
        const val SOURCE_MORE_OPTIONS = "more_options"
        const val SOURCE_RULER = "ruler"
    }
}
