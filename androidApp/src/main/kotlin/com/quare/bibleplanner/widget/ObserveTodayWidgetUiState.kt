package com.quare.bibleplanner.widget

import com.quare.bibleplanner.core.preferences.materialyou.domain.usecase.GetIsDynamicColorsEnabledFlow
import com.quare.bibleplanner.core.preferences.themeselection.domain.usecase.GetContrastTypeFlow
import com.quare.bibleplanner.core.preferences.themeselection.domain.usecase.GetThemeOptionFlow
import com.quare.bibleplanner.core.provider.language.domain.usecase.GetAppLanguageFlow
import com.quare.bibleplanner.core.todayreading.domain.usecase.ObserveTodayReadingDays
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update

// Why: everything the widget draws, so that what redraws it and what it draws can't disagree.
internal class ObserveTodayWidgetUiState(
    private val observeTodayReadingDays: ObserveTodayReadingDays,
    private val getThemeOptionFlow: GetThemeOptionFlow,
    private val getContrastTypeFlow: GetContrastTypeFlow,
    private val getIsDynamicColorsEnabledFlow: GetIsDynamicColorsEnabledFlow,
    private val getAppLanguageFlow: GetAppLanguageFlow,
    private val contentMapper: TodayWidgetContentMapper,
) {
    private val dateChanges = MutableStateFlow(0)

    /*
     * Why: in the background nothing in the app tells that the date changed, and the drawing of the last seconds may
     * still be collecting this, which reads the date when it starts.
     */
    fun onDateChanged() {
        dateChanges.update { count -> count + 1 }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<TodayWidgetUiState> = dateChanges
        .flatMapLatest {
            combine(
                observeTodayReadingDays(),
                getAppLanguageFlow(),
                observeLook(),
            ) { days, language, look ->
                TodayWidgetUiState(
                    content = contentMapper.map(
                        day = days.first(),
                        language = language,
                    ),
                    look = look,
                )
            }
        }.distinctUntilChanged()

    private fun observeLook(): Flow<TodayWidgetLook> = combine(
        getThemeOptionFlow(),
        getContrastTypeFlow(),
        getIsDynamicColorsEnabledFlow(),
        ::TodayWidgetLook,
    )
}
