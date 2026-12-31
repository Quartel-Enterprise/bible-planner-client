package com.quare.bibleplanner.feature.testertools.data.repository

import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ListeningDateProvider
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.feature.testertools.data.datasource.TesterActionsRemoteDataSource
import com.quare.bibleplanner.feature.testertools.data.mapper.TesterActionsMapper
import com.quare.bibleplanner.feature.testertools.domain.model.TesterAction
import com.quare.bibleplanner.feature.testertools.domain.model.TesterActionResult
import com.quare.bibleplanner.feature.testertools.domain.repository.TesterActionsRepository

internal class TesterActionsRepositoryImpl(
    private val remoteDataSource: TesterActionsRemoteDataSource,
    private val mapper: TesterActionsMapper,
    private val dateProvider: ListeningDateProvider,
) : TesterActionsRepository {
    override suspend fun run(action: TesterAction): TesterActionResult = suspendRunCatching {
        remoteDataSource.run(
            mapper.toRequest(
                action = action,
                utcOffsetMinutes = dateProvider.utcOffsetMinutes,
            ),
        )
    }.fold(
        onSuccess = { response ->
            TesterActionResult.Done(
                isProAccount = response.isPro,
                quotas = mapper.toModels(response),
            )
        },
        onFailure = { throwable -> TesterActionResult.Refused(mapper.toFailure(throwable)) },
    )
}
