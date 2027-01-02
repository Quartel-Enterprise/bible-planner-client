package com.quare.bibleplanner.domain.usecase.impl

import com.quare.bibleplanner.core.books.domain.usecase.InitializeBibleVersionsUseCase
import com.quare.bibleplanner.core.books.domain.usecase.InitializeBooksIfNeededUseCase
import com.quare.bibleplanner.core.books.domain.usecase.ObserveBibleVersionsUseCase
import com.quare.bibleplanner.core.devices.domain.usecase.ObserveCurrentDeviceRevoked
import com.quare.bibleplanner.core.devices.domain.usecase.ObserveDeviceRegistration
import com.quare.bibleplanner.core.episodes.domain.usecase.ApplyKeptEpisodeVote
import com.quare.bibleplanner.core.installattribution.domain.usecase.ReportAppInstall
import com.quare.bibleplanner.core.plan.domain.usecase.EnsureDefaultPlanStartDateUseCase
import com.quare.bibleplanner.core.plan.domain.usecase.MigratePlanPreferencesToSyncStoreUseCase
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.ObserveTesterUserProperty
import com.quare.bibleplanner.core.provider.billing.domain.usecase.SyncBillingUserId
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.ReadingReminderScheduler
import com.quare.bibleplanner.core.remoteconfig.domain.service.RemoteConfigService
import com.quare.bibleplanner.core.studyunlock.domain.usecase.GatherAdsConsentIfEnabled
import com.quare.bibleplanner.core.sync.domain.usecase.ObserveSync
import com.quare.bibleplanner.domain.usecase.ContentRefreshUseCases
import com.quare.bibleplanner.domain.usecase.InitializeAppContent
import com.quare.bibleplanner.domain.usecase.PreferenceSyncUseCases
import com.quare.bibleplanner.domain.usecase.PromptUseCases
import com.quare.bibleplanner.feature.applanguage.domain.usecase.ObserveAppLocale
import com.quare.bibleplanner.feature.bibleversion.domain.usecase.ObserveSelectedVersionUseCase
import com.quare.bibleplanner.feature.logout.domain.usecase.HandleCurrentDeviceRevoked
import com.quare.bibleplanner.feature.logout.domain.usecase.ObserveSessionLoss
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch

internal class InitializeAppContentUseCase(
    private val initializeBooksIfNeeded: InitializeBooksIfNeededUseCase,
    private val initializeBibleVersions: InitializeBibleVersionsUseCase,
    private val observeBibleVersions: ObserveBibleVersionsUseCase,
    private val migratePlanPreferencesToSyncStore: MigratePlanPreferencesToSyncStoreUseCase,
    private val ensureDefaultPlanStartDate: EnsureDefaultPlanStartDateUseCase,
    private val observeSelectedVersion: ObserveSelectedVersionUseCase,
    private val observeAppLocale: ObserveAppLocale,
    private val preferenceSyncUseCases: PreferenceSyncUseCases,
    private val observeSync: ObserveSync,
    private val observeTesterUserProperty: ObserveTesterUserProperty,
    private val observeDeviceRegistration: ObserveDeviceRegistration,
    private val observeCurrentDeviceRevoked: ObserveCurrentDeviceRevoked,
    private val handleCurrentDeviceRevoked: HandleCurrentDeviceRevoked,
    private val observeSessionLoss: ObserveSessionLoss,
    private val syncBillingUserId: SyncBillingUserId,
    private val gatherAdsConsentIfEnabled: GatherAdsConsentIfEnabled,
    private val reportAppInstall: ReportAppInstall,
    private val applyKeptEpisodeVote: ApplyKeptEpisodeVote,
    private val contentRefreshUseCases: ContentRefreshUseCases,
    private val readingReminderScheduler: ReadingReminderScheduler,
    private val promptUseCases: PromptUseCases,
    // Why: unused, but injecting it initializes remote config; do not remove.
    private val remoteConfig: RemoteConfigService,
) : InitializeAppContent {
    override operator fun invoke(coroutineScope: CoroutineScope) {
        /*
         * Why: on its own and first, so a step below that stalls or fails doesn't keep the first opening from being
         * recorded, nor an early paywall or error from being noticed.
         */
        coroutineScope.launch { promptUseCases.observeReviewMoments() }
        coroutineScope.launch {
            // Why: legacy DataStore plan preferences must reach the synced store before anything reads them.
            migratePlanPreferencesToSyncStore()
            val initializeBooksDeferred = async { initializeBooksIfNeeded() }
            val initializeBibleVersionsDeferred = async { initializeBibleVersions() }
            val ensureStartDateDeferred = async { ensureDefaultPlanStartDate() }
            listOf(
                initializeBooksDeferred,
                initializeBibleVersionsDeferred,
                ensureStartDateDeferred,
            ).joinAll()
            launch { observeBibleVersions() }
            launch { observeAppLocale() }
            launch { preferenceSyncUseCases.observeThemeSync() }
            launch { preferenceSyncUseCases.observeDynamicColorsSync() }
            launch { preferenceSyncUseCases.observeLanguageSync() }
            launch { preferenceSyncUseCases.observeStudySuggestionSync() }
            launch { preferenceSyncUseCases.observeSelectedVersionSync() }
            launch { observeTesterUserProperty() }
            launch { observeDeviceRegistration() }
            launch { observeCurrentDeviceRevoked().collect { handleCurrentDeviceRevoked() } }
            launch { observeSessionLoss() }
            launch { syncBillingUserId() }
            launch { promptUseCases.observePaymentFailedNotice() }
            launch { gatherAdsConsentIfEnabled() }
            launch { reportAppInstall() }
            launch { applyKeptEpisodeVote() }
            launch { contentRefreshUseCases.prefetchLegalDocuments() }
            launch { contentRefreshUseCases.refreshCovers() }
            launch { readingReminderScheduler.onAppOpen() }
            // Why: launched after book rows exist so remote favorites can be applied to them.
            launch { observeSync() }
            observeSelectedVersion()
        }
    }
}
