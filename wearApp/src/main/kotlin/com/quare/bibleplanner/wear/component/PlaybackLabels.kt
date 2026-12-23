package com.quare.bibleplanner.wear.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.wear.R
import java.text.NumberFormat

@Composable
internal fun getSleepTimerLabel(
    option: ListeningSleepTimerOption,
    endLabel: String,
): String = when (option) {
    ListeningSleepTimerOption.OFF -> stringResource(R.string.wear_listening_timer_off)
    ListeningSleepTimerOption.FIFTEEN_MINUTES -> stringResource(R.string.wear_listening_timer_minutes, 15)
    ListeningSleepTimerOption.THIRTY_MINUTES -> stringResource(R.string.wear_listening_timer_minutes, 30)
    ListeningSleepTimerOption.END_OF_CHAPTER -> endLabel
}

internal fun Float.toSpeedLabel(): String {
    val format = NumberFormat.getNumberInstance().apply {
        minimumFractionDigits = 1
        maximumFractionDigits = 2
    }
    return "${format.format(this)}×"
}
