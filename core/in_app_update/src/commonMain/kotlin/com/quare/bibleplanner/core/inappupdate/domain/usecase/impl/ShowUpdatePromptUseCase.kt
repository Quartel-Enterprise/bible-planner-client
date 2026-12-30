package com.quare.bibleplanner.core.inappupdate.domain.usecase.impl

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.inappupdate.domain.PromptedVersionPreferences
import com.quare.bibleplanner.core.inappupdate.domain.UpdatePromptPreferences
import com.quare.bibleplanner.core.inappupdate.domain.model.PromptedVersionModel
import com.quare.bibleplanner.core.inappupdate.domain.model.UpdateAvailability
import com.quare.bibleplanner.core.inappupdate.domain.usecase.InstallDownloadedUpdate
import com.quare.bibleplanner.core.inappupdate.domain.usecase.ShowUpdatePrompt
import com.quare.bibleplanner.core.inappupdate.domain.usecase.StartUpdate
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.InAppUpdateNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.provider.platform.isAndroid
import com.quare.bibleplanner.core.utils.version.VersionComparator

internal class ShowUpdatePromptUseCase(
    private val platform: Platform,
    private val startUpdate: StartUpdate,
    private val installDownloadedUpdate: InstallDownloadedUpdate,
    private val navigator: Navigator,
    private val updatePromptPreferences: UpdatePromptPreferences,
    private val promptedVersionPreferences: PromptedVersionPreferences,
    private val currentTimestampProvider: CurrentTimestampProvider,
    private val trackEvent: TrackEvent,
) : ShowUpdatePrompt {
    override suspend fun invoke(
        availability: UpdateAvailability.Pending,
        source: String,
    ) {
        updatePromptPreferences.setLastPromptedAt(currentTimestampProvider.getCurrentTimestamp())
        when (availability) {
            is UpdateAvailability.Available -> showAvailableUpdate(
                availability = availability,
                source = source,
            )

            UpdateAvailability.Downloaded -> installDownloadedUpdate()
        }
    }

    private suspend fun showAvailableUpdate(
        availability: UpdateAvailability.Available,
        source: String,
    ) {
        recordPromptedVersion(availability.versionId)
        if (platform.isAndroid()) {
            trackEvent(
                name = AnalyticsEventNames.UPDATE_PROMPT_SHOWN,
                params = mapOf(AnalyticsParams.SOURCE to source),
            )
            startUpdate()
        } else {
            navigator.navigate(
                InAppUpdateNavRoute(
                    versionName = availability.versionName,
                    source = source,
                ),
            )
        }
    }

    // Why: a store can answer with the older version for a while, and that must not make the newer one start over.
    private suspend fun recordPromptedVersion(versionId: String) {
        val previous = promptedVersionPreferences.getPromptedVersion()
        val isNewerVersion = previous == null || VersionComparator.compare(versionId, previous.versionId) > 0
        promptedVersionPreferences.setPromptedVersion(
            if (isNewerVersion) {
                PromptedVersionModel(
                    versionId = versionId,
                    promptCount = 1,
                )
            } else {
                previous.copy(promptCount = previous.promptCount + 1)
            },
        )
    }
}
