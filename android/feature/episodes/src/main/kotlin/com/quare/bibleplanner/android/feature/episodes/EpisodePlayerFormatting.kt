package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import java.text.NumberFormat
import kotlin.time.Duration

private const val CLOCK_SECONDS_DIGITS = 2
private const val SPEED_FRACTION_DIGITS = 2

internal fun Duration.toClockText(): String = coerceAtLeast(Duration.ZERO).toComponents { minutes, seconds, _ ->
    "$minutes:${seconds.toString().padStart(CLOCK_SECONDS_DIGITS, '0')}"
}

// Why: the decimal separator follows the app's language ("0,75×" in Portuguese).
@Composable
internal fun speedText(speed: Float): String {
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) {
        NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = SPEED_FRACTION_DIGITS }
    }
    return stringResource(
        R.string.episode_player_speed_value,
        format.format(speed.toDouble()),
    )
}

// Why: chapters read "Genesis 1–2", or "Genesis 1" for an episode of one; an introduction has none.
@Composable
internal fun chaptersText(
    bookName: String,
    firstChapter: Int?,
    lastChapter: Int?,
): String? {
    if (firstChapter == null || lastChapter == null) return null
    return if (firstChapter == lastChapter) {
        stringResource(
            R.string.episode_player_chapter,
            bookName,
            firstChapter,
        )
    } else {
        stringResource(
            R.string.episode_player_chapters,
            bookName,
            firstChapter,
            lastChapter,
        )
    }
}

@Composable
internal fun ListeningSleepTimerOption.toLabel(): String = stringResource(
    when (this) {
        ListeningSleepTimerOption.OFF -> R.string.episode_player_sleep_timer_off
        ListeningSleepTimerOption.FIFTEEN_MINUTES -> R.string.episode_player_sleep_timer_fifteen
        ListeningSleepTimerOption.THIRTY_MINUTES -> R.string.episode_player_sleep_timer_thirty
        ListeningSleepTimerOption.END_OF_CHAPTER -> R.string.episode_player_sleep_timer_end_of_episode
    },
)
