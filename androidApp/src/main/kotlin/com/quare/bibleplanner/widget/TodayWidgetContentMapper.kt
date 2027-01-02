package com.quare.bibleplanner.widget

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import com.quare.bibleplanner.R
import com.quare.bibleplanner.core.books.util.toReadingLabel
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.todayreading.domain.mapper.toState
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingDayModel
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingModel
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.locale.toLocaleTag
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

/*
 * Why: in the language chosen in the app, which the system doesn't know. It comes as a parameter and not from the
 * process, so a change of it draws the widget again with no activity to tell the process.
 */
internal class TodayWidgetContentMapper(
    private val context: Context,
) {
    fun map(
        day: TodayReadingDayModel,
        language: Language,
    ): TodayWidgetContent {
        val locale = Locale.forLanguageTag(language.toLocaleTag())
        val resources = context
            .createConfigurationContext(Configuration().apply { setLocale(locale) })
            .resources
        val reading = day.reading
        return TodayWidgetContent(
            state = reading.toState(),
            title = resources.getString(reading.toTitleRes()),
            headline = when (reading) {
                is TodayReadingModel.Due -> reading.passages.toReadingLabel(language)
                is TodayReadingModel.UpToDate -> reading.nextPassages.toReadingLabel(language)
                is TodayReadingModel.PlanDone -> resources.toDaysRead(reading.totalDays)
            },
            detail = reading.toDetail(resources),
            progress = day.planProgress.toFloat(),
            progressText = resources.getString(
                R.string.today_widget_progress,
                locale.formatPercent(day.planProgress),
            ),
            markAsReadText = resources.getString(R.string.today_widget_mark_as_read),
            dayToRead = (reading as? TodayReadingModel.Due)?.day,
        )
    }

    private fun TodayReadingModel.toTitleRes(): Int = when (this) {
        is TodayReadingModel.Due -> when (mode) {
            PlanMode.New -> R.string.today_widget_title_first
            PlanMode.Behind -> R.string.today_widget_title_late
            else -> R.string.today_widget_title_today
        }

        is TodayReadingModel.UpToDate ->
            if (mode == PlanMode.Ahead) R.string.today_widget_title_ahead else R.string.today_widget_title_up_to_date

        is TodayReadingModel.PlanDone -> R.string.today_widget_title_plan_done
    }

    private fun TodayReadingModel.toDetail(resources: Resources): String = when (this) {
        is TodayReadingModel.Due -> resources.getString(
            if (mode == PlanMode.Behind) R.string.today_widget_day_late else R.string.today_widget_day,
            dayIndex,
            totalDays,
        )

        is TodayReadingModel.UpToDate -> resources.getString(
            if (mode == PlanMode.Ahead) R.string.today_widget_next_day else R.string.today_widget_tomorrow,
            nextDayIndex,
        )

        is TodayReadingModel.PlanDone -> ""
    }

    // Why: rounded down, since the last days of the plan would otherwise read as 100% with one still to read.
    private fun Locale.formatPercent(progress: Double): String = NumberFormat
        .getPercentInstance(this)
        .apply { roundingMode = RoundingMode.DOWN }
        .format(progress)

    private fun Resources.toDaysRead(totalDays: Int): String =
        getQuantityString(R.plurals.today_widget_days_read, totalDays, totalDays)
}
