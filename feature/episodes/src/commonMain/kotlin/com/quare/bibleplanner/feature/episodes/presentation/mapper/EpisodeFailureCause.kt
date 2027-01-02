package com.quare.bibleplanner.feature.episodes.presentation.mapper

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel

// Why: null is a refusal, which no message about the connection explains.
internal fun EpisodeFailureModel.toConnectionFailureCauseOrNull(): ConnectionFailureCause? = when (this) {
    EpisodeFailureModel.NO_CONNECTION -> ConnectionFailureCause.OFFLINE

    EpisodeFailureModel.NO_ANSWER -> ConnectionFailureCause.UNCONFIRMED

    EpisodeFailureModel.UNAVAILABLE -> ConnectionFailureCause.SERVER

    EpisodeFailureModel.LOGIN_REQUIRED,
    EpisodeFailureModel.PRO_REQUIRED,
    EpisodeFailureModel.NOT_FOUND,
    EpisodeFailureModel.APP_CHECK_REJECTED,
    -> null
}
