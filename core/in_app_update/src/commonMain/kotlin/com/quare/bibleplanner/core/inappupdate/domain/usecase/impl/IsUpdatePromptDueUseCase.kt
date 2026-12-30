package com.quare.bibleplanner.core.inappupdate.domain.usecase.impl

import com.quare.bibleplanner.core.date.HasCooldownElapsedUseCase
import com.quare.bibleplanner.core.inappupdate.domain.PromptedVersionPreferences
import com.quare.bibleplanner.core.inappupdate.domain.UpdatePromptPreferences
import com.quare.bibleplanner.core.inappupdate.domain.model.UpdateAvailability
import com.quare.bibleplanner.core.inappupdate.domain.usecase.IsUpdatePromptDue
import com.quare.bibleplanner.core.utils.version.VersionComparator
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days

internal class IsUpdatePromptDueUseCase(
    private val updatePromptPreferences: UpdatePromptPreferences,
    private val promptedVersionPreferences: PromptedVersionPreferences,
    private val hasCooldownElapsed: HasCooldownElapsedUseCase,
) : IsUpdatePromptDue {
    private val secondPromptCooldown: Duration = 3.days
    private val nextPromptsCooldown: Duration = 7.days

    override suspend fun invoke(availability: UpdateAvailability.Available): Boolean {
        val promptedVersion = promptedVersionPreferences.getPromptedVersion() ?: return true
        /*
         * Why: after a release, a store's servers can answer with either version for a while, so only a newer version
         * starts over; going back to the older one keeps waiting.
         */
        val isNewerVersion = VersionComparator.compare(availability.versionId, promptedVersion.versionId) > 0
        return isNewerVersion ||
            hasCooldownElapsed(
                lastOccurredAt = updatePromptPreferences.getLastPromptedAt(),
                cooldown = if (promptedVersion.promptCount == 1) secondPromptCooldown else nextPromptsCooldown,
            )
    }
}
