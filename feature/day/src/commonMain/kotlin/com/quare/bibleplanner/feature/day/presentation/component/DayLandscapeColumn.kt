package com.quare.bibleplanner.feature.day.presentation.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.core.provider.platform.Platform

private val readingContentMaxWidth = 560.dp

// Why: the landscape day and its skeleton share this column, so nothing moves when the day arrives.
@Composable
internal fun DayLandscapeColumn(
    platform: Platform,
    onBackClick: () -> Unit,
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = readingContentMaxWidth)
                .fillMaxHeight(),
        ) {
            DayLandscapeHeader(
                platform = platform,
                onBackClick = onBackClick,
                modifier = Modifier.padding(top = 4.dp),
                title = title,
            )
            content()
        }
    }
}
