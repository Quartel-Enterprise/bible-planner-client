package com.quare.bibleplanner.feature.episodes.presentation.mapper

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel

// Why: null is a refusal or a failure nobody can name, which no message about the connection explains.
internal fun EpisodeFailureModel.toConnectionFailureCauseOrNull(): ConnectionFailureCause? = when (this) {
    EpisodeFailureModel.NO_CONNECTION -> ConnectionFailureCause.OFFLINE

    EpisodeFailureModel.NO_ANSWER -> ConnectionFailureCause.UNCONFIRMED

    EpisodeFailureModel.SLOW_NETWORK -> ConnectionFailureCause.SLOW_NETWORK

    EpisodeFailureModel.CAPTIVE_PORTAL -> ConnectionFailureCause.CAPTIVE_PORTAL

    EpisodeFailureModel.WRONG_CLOCK -> ConnectionFailureCause.WRONG_CLOCK

    EpisodeFailureModel.SERVER_TROUBLE -> ConnectionFailureCause.SERVER

    EpisodeFailureModel.LOGIN_REQUIRED,
    EpisodeFailureModel.PRO_REQUIRED,
    EpisodeFailureModel.NOT_FOUND,
    EpisodeFailureModel.UNAVAILABLE,
    EpisodeFailureModel.APP_CHECK_REJECTED,
    -> null
}
