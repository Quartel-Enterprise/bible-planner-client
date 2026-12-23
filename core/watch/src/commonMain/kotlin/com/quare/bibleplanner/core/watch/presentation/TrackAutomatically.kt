package com.quare.bibleplanner.core.watch.presentation

import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent

internal fun EventAnalytics.trackAutomatically(trackEvent: TrackEvent) {
    if (this is EventAnalytics.Track.Automatic) {
        trackEvent(
            name = name,
            params = params,
        )
    }
}
