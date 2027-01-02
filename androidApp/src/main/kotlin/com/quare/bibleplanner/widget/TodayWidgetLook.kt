package com.quare.bibleplanner.widget

import com.quare.bibleplanner.core.model.theme.ContrastType
import com.quare.bibleplanner.core.model.theme.Theme

internal data class TodayWidgetLook(
    val theme: Theme,
    val contrastType: ContrastType,
    val isDynamic: Boolean,
)
