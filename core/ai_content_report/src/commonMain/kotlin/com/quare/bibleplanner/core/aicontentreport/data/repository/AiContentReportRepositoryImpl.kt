package com.quare.bibleplanner.core.aicontentreport.data.repository

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.aicontentreport.data.datasource.AiContentReportRemoteDataSource
import com.quare.bibleplanner.core.aicontentreport.data.mapper.AiContentReportFailureMapper
import com.quare.bibleplanner.core.aicontentreport.data.mapper.AiContentReportRequestMapper
import com.quare.bibleplanner.core.aicontentreport.data.model.AccountReport
import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportFailure
import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportModel
import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportResult
import com.quare.bibleplanner.core.aicontentreport.domain.model.ReportedAiContentModel
import com.quare.bibleplanner.core.aicontentreport.domain.repository.AiContentReportRepository
import com.quare.bibleplanner.core.provider.language.domain.usecase.GetAppLanguageFlow
import com.quare.bibleplanner.core.user.domain.usecase.IsSignedOut
import com.quare.bibleplanner.core.user.domain.usecase.ObserveAuthenticatedUserId
import com.quare.bibleplanner.core.user.domain.usecase.ObserveSettledUserId
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

internal class AiContentReportRepositoryImpl(
    private val remoteDataSource: AiContentReportRemoteDataSource,
    private val requestMapper: AiContentReportRequestMapper,
    private val failureMapper: AiContentReportFailureMapper,
    private val getAppLanguageFlow: GetAppLanguageFlow,
    private val observeAuthenticatedUserId: ObserveAuthenticatedUserId,
    private val observeSettledUserId: ObserveSettledUserId,
    private val isSignedOut: IsSignedOut,
) : AiContentReportRepository {
    private val logger = Logger.withTag(LOG_TAG)

    /*
     * Why: kept only while the app is open. After that the button offers to report again, and the backend answers a
     * text the account already reported as a success, without counting it.
     */
    private val reports: MutableStateFlow<Set<AccountReport>> = MutableStateFlow(emptySet())

    override suspend fun send(report: AiContentReportModel): AiContentReportResult {
        val userId = observeAuthenticatedUserId().first()
        if (userId == null && isSignedOut()) return AiContentReportResult.Failed(AiContentReportFailure.SessionEnded)
        return suspendRunCatching {
            remoteDataSource.send(
                requestMapper.map(
                    report = report,
                    language = getAppLanguageFlow().first(),
                ),
            )
        }.fold(
            onSuccess = {
                rememberReport(
                    report = report,
                    userId = userId ?: observeAuthenticatedUserId().first(),
                )
                AiContentReportResult.Sent
            },
            onFailure = { throwable ->
                val failure = mapFailure(
                    throwable = throwable,
                    hasSession = userId != null,
                )
                if (failure == AiContentReportFailure.Unavailable) {
                    logger.e(throwable) { "Could not send the report" }
                }
                AiContentReportResult.Failed(failure)
            },
        )
    }

    /*
     * Why: a session whose refresh failed is still the person's and heals by itself, so a request refused without it says
     * nothing about the session having ended.
     */
    private fun mapFailure(
        throwable: Throwable,
        hasSession: Boolean,
    ): AiContentReportFailure {
        val failure = failureMapper.map(throwable)
        return if (failure == AiContentReportFailure.SessionEnded && !hasSession) {
            AiContentReportFailure.Unavailable
        } else {
            failure
        }
    }

    private fun rememberReport(
        report: AiContentReportModel,
        userId: String?,
    ) {
        userId?.let { safeUserId -> reports.update { sent -> sent + report.toAccountReport(safeUserId) } }
    }

    // Why: by account, so one that signs in after another doesn't find its texts marked.
    override fun observeReported(): Flow<Set<ReportedAiContentModel>> = combine(
        reports,
        observeSettledUserId(),
    ) { sent, userId ->
        sent
            .filter { report -> report.userId == userId }
            .map(AccountReport::content)
            .toSet()
    }

    private fun AiContentReportModel.toAccountReport(userId: String): AccountReport = AccountReport(
        userId = userId,
        content = ReportedAiContentModel(
            source = source,
            content = content,
        ),
    )

    private companion object {
        const val LOG_TAG = "AiContentReport"
    }
}
