package com.quare.bibleplanner.core.review.domain

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.route.ChapterStudyNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute

// Why: on a wide window the study beside the reader is an entry of its own, over the reader's.
val List<NavKey>.isReaderOnTop: Boolean
    get() = lastOrNull().let { route ->
        route is ReadNavRoute || (route is ChapterStudyNavRoute && route.isCompanion)
    }
