package com.quare.bibleplanner.feature.reportaicontent.presentation.factory

internal fun interface LoadReportReference {
    suspend operator fun invoke(reference: String?): String
}
