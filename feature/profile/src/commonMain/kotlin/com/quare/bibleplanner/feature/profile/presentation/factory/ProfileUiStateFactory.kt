package com.quare.bibleplanner.feature.profile.presentation.factory

import com.quare.bibleplanner.core.books.domain.usecase.GetSelectedBibleFlowUseCase
import com.quare.bibleplanner.core.books.domain.usecase.GetSelectedVersionIdFlow
import com.quare.bibleplanner.core.connection.domain.usecase.ObserveConnectionTrouble
import com.quare.bibleplanner.core.date.GetToday
import com.quare.bibleplanner.core.date.ObserveToday
import com.quare.bibleplanner.core.devsignin.domain.usecase.IsTestSignInAvailable
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatus
import com.quare.bibleplanner.core.model.theme.ContrastType
import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.core.plan.domain.usecase.GetPlanStartDateFlowUseCase
import com.quare.bibleplanner.core.preferences.studysuggestion.domain.usecase.ObserveStudySuggestionSettings
import com.quare.bibleplanner.core.profile.domain.usecase.ObserveUserProfile
import com.quare.bibleplanner.core.provider.ads.domain.service.AdsConsentService
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetSubscriptionStatusFlowUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveInstagramLinkVisible
import com.quare.bibleplanner.core.provider.language.domain.usecase.GetAppLanguageFlow
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.provider.platform.isAndroid
import com.quare.bibleplanner.core.provider.platform.isApple
import com.quare.bibleplanner.core.provider.platform.isMobile
import com.quare.bibleplanner.core.provider.platform.isMobileAppOffered
import com.quare.bibleplanner.core.provider.room.dao.BibleVersionDao
import com.quare.bibleplanner.core.readingreminder.domain.usecase.ObserveActiveReadingReminder
import com.quare.bibleplanner.core.verseannotations.domain.model.AnnotatedPassage
import com.quare.bibleplanner.core.verseannotations.domain.model.VersionAnnotationCount
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ObserveAnnotatedPassages
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ObserveVersionAnnotationCounts
import com.quare.bibleplanner.feature.profile.domain.model.AccountStatusModel
import com.quare.bibleplanner.feature.profile.domain.usecase.GetSelectedVersionDownloadedChaptersFlowUseCase
import com.quare.bibleplanner.feature.profile.domain.usecase.ObserveShowDonateOptionUseCase
import com.quare.bibleplanner.feature.profile.domain.usecase.ProfileThemeUseCases
import com.quare.bibleplanner.feature.profile.generated.ProfileBuildKonfig
import com.quare.bibleplanner.feature.profile.presentation.model.AnnotationsSummaryModel
import com.quare.bibleplanner.feature.profile.presentation.model.OtherVersionAnnotationCountModel
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileColorScheme
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileUiState
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.scan
import software.quare.loadable.Loadable
import software.quare.loadable.toLoaded

internal class ProfileUiStateFactory(
    private val getSubscriptionStatusFlow: GetSubscriptionStatusFlowUseCase?,
    private val isInstagramLinkVisible: ObserveInstagramLinkVisible,
    private val shouldShowDonateOption: ObserveShowDonateOptionUseCase,
    private val getPlanStartDate: GetPlanStartDateFlowUseCase,
    private val themeUseCases: ProfileThemeUseCases,
    private val sessionStatus: StateFlow<SessionStatus>,
    private val observeUserProfile: ObserveUserProfile,
    private val bibleVersionDao: BibleVersionDao,
    private val getSelectedVersionDownloadedChapters: GetSelectedVersionDownloadedChaptersFlowUseCase,
    private val getSelectedBible: GetSelectedBibleFlowUseCase,
    private val getAppLanguageFlow: GetAppLanguageFlow,
    private val observeActiveReadingReminder: ObserveActiveReadingReminder,
    private val observeStudySuggestionSettings: ObserveStudySuggestionSettings,
    private val getSelectedVersionId: GetSelectedVersionIdFlow,
    private val observeAnnotatedPassages: ObserveAnnotatedPassages,
    private val observeVersionAnnotationCounts: ObserveVersionAnnotationCounts,
    private val adsConsentService: AdsConsentService,
    private val platform: Platform,
    private val getToday: GetToday,
    private val observeToday: ObserveToday,
    private val isTestSignInAvailable: IsTestSignInAvailable,
    private val observeConnectionTrouble: ObserveConnectionTrouble,
) {
    private val settledStatuses = setOf(DownloadStatus.DONE, DownloadStatus.NOT_STARTED)

    fun createInitialState(): ProfileUiState = ProfileUiState(
        accountStatusModel = AccountStatusModel.Loading,
        subscriptionStatus = Loadable.Loading,
        isProCardVisible = true.toLoaded(),
        shouldShowDonateOption = Loadable.Loading,
        isInstagramLinkVisible = Loadable.Loading,
        theme = Loadable.Loading,
        colorScheme = Loadable.Loading,
        selectedLanguage = Loadable.Loading,
        bibleVersionName = Loadable.Loading,
        bibleDownloadProgress = Loadable.Loading,
        planStartDate = Loadable.Loading,
        readingReminder = Loadable.Loading,
        isReadingReminderRowVisible = platform.isAndroid() || platform.isApple(),
        studySuggestion = Loadable.Loading,
        annotationsSummary = Loadable.Loading,
        currentDate = getToday(),
        appVersion = ProfileBuildKonfig.APP_VERSION,
        /*
         * Why: only the mobile apps can ask their store for a newer version; the Mac App Store updates the Mac app on
         * its own, and the web is always the latest.
         */
        isUpdateRowVisible = platform.isMobile(),
        isCheckingForUpdate = false,
        isPrivacyOptionsVisible = adsConsentService.isPrivacyOptionsRequired.value,
        isRatingStoreChooserVisible = false,
        isMobileAppRowVisible = platform.isMobileAppOffered(),
        // Why: the debug screen changes a test account on the server, which only a build that signs in to one can do.
        isTestSignInAvailable = isTestSignInAvailable(),
        connectionTrouble = null,
    )

    fun create(initialState: ProfileUiState): Flow<ProfileUiState> = merge(
        getProfileScreenRemoteConfigsFlow().map { remoteConfigs ->
            { state: ProfileUiState ->
                state.copy(
                    shouldShowDonateOption = remoteConfigs.shouldShowDonate.toLoaded(),
                    isInstagramLinkVisible = remoteConfigs.isInstagramVisible.toLoaded(),
                )
            }
        },
        getThemeConfigurationFlow().map { themeConfiguration ->
            { state: ProfileUiState ->
                state.copy(
                    theme = themeConfiguration.theme.toLoaded(),
                    colorScheme = themeConfiguration.toColorScheme().toLoaded(),
                )
            }
        },
        getAppLanguageFlow().map { language ->
            { state: ProfileUiState -> state.copy(selectedLanguage = language.toLoaded()) }
        },
        getPlanStartDate().map { startDate ->
            { state: ProfileUiState -> state.copy(planStartDate = startDate.toLoaded()) }
        },
        observeToday().map { today ->
            { state: ProfileUiState -> state.copy(currentDate = today) }
        },
        observeActiveReadingReminder().map { settings ->
            { state: ProfileUiState -> state.copy(readingReminder = settings.toLoaded()) }
        },
        observeStudySuggestionSettings().map { settings ->
            { state: ProfileUiState -> state.copy(studySuggestion = settings.toLoaded()) }
        },
        observeSubscriptionStatus().map { subscriptionStatus ->
            { state: ProfileUiState -> state.copy(subscriptionStatus = subscriptionStatus.toLoaded()) }
        },
        observeAccountStatus().map { accountStatusModel ->
            { state: ProfileUiState -> state.copy(accountStatusModel = accountStatusModel) }
        },
        observeAnnotationsSummary().map { summary ->
            { state: ProfileUiState -> state.copy(annotationsSummary = summary.toLoaded()) }
        },
        adsConsentService.isPrivacyOptionsRequired.map { isRequired ->
            { state: ProfileUiState -> state.copy(isPrivacyOptionsVisible = isRequired) }
        },
        observeConnectionTrouble().map { trouble ->
            { state: ProfileUiState -> state.copy(connectionTrouble = trouble?.cause) }
        },
        getBibleRowFlow().map { bibleRow ->
            { state: ProfileUiState ->
                state.copy(
                    bibleVersionName = bibleRow.name.toLoaded(),
                    bibleDownloadProgress = bibleRow.downloadProgress.toLoaded(),
                )
            }
        },
    ).scan(initialState) { state, reduce -> reduce(state) }

    private fun observeSubscriptionStatus(): Flow<SubscriptionStatus?> =
        getSubscriptionStatusFlow?.invoke() ?: flowOf(null)

    private fun observeAnnotationsSummary(): Flow<AnnotationsSummaryModel> = getSelectedVersionId()
        .flatMapLatest { versionId ->
            combine(
                observeAnnotatedPassages(versionId),
                observeVersionAnnotationCounts(),
            ) { passages, versionCounts ->
                createAnnotationsSummary(
                    selectedVersionId = versionId,
                    passages = passages,
                    versionCounts = versionCounts,
                )
            }
        }.distinctUntilChanged()

    private fun createAnnotationsSummary(
        selectedVersionId: String,
        passages: List<AnnotatedPassage>,
        versionCounts: List<VersionAnnotationCount>,
    ): AnnotationsSummaryModel = AnnotationsSummaryModel(
        highlightCount = passages.count { it.allHighlightColors.isNotEmpty() },
        savedCount = passages.count { it.isSaved },
        noteCount = passages.count { it.note != null },
        otherVersions = versionCounts
            .filter { it.bibleVersionId != selectedVersionId }
            .sortedByDescending { it.count }
            .map { versionCount ->
                OtherVersionAnnotationCountModel(
                    versionAbbreviation = versionCount.bibleVersionId.uppercase(),
                    count = versionCount.count,
                )
            },
    )

    private fun getBibleRowFlow(): Flow<BibleRow> = combine(
        getSelectedBible(),
        bibleVersionDao.getAllVersionsFlow(),
        getSelectedVersionDownloadedChapters(),
    ) { selectedBible, allVersions, downloadedChaptersCount ->
        val bibleVersionEntity = allVersions.find { it.id == selectedBible?.version?.id }
        val downloadProgress = if (bibleVersionEntity == null || bibleVersionEntity.status in settledStatuses) {
            null
        } else {
            downloadedChaptersCount.toFloat() / bibleVersionEntity.totalChapters
        }
        BibleRow(
            name = selectedBible?.version?.name,
            downloadProgress = downloadProgress,
        )
    }.distinctUntilChanged()

    private fun getThemeConfigurationFlow(): Flow<ThemeConfiguration> = combine(
        themeUseCases.getThemeOptionFlow(),
        themeUseCases.getContrastTypeFlow(),
        themeUseCases.getIsDynamicColorsEnabledFlow(),
    ) { theme, contrast, isDynamic ->
        ThemeConfiguration(
            theme = theme,
            contrast = contrast,
            isDynamicColorsEnabled = isDynamic,
        )
    }.distinctUntilChanged()

    private fun getProfileScreenRemoteConfigsFlow(): Flow<RemoteConfigs> = combine(
        isInstagramLinkVisible(),
        shouldShowDonateOption(),
    ) { isInstagramVisible, shouldShowDonate ->
        RemoteConfigs(
            isInstagramVisible = isInstagramVisible,
            shouldShowDonate = shouldShowDonate,
        )
    }.distinctUntilChanged()

    private fun observeAccountStatus(): Flow<AccountStatusModel> = sessionStatus.flatMapLatest { status ->
        when (status) {
            is SessionStatus.Authenticated -> observeUserProfile().map { profile ->
                profile?.let(AccountStatusModel::LoggedIn) ?: AccountStatusModel.Error
            }

            SessionStatus.Initializing -> flowOf(AccountStatusModel.Loading)

            is SessionStatus.NotAuthenticated -> flowOf(AccountStatusModel.LoggedOut)

            is SessionStatus.RefreshFailure -> flowOf(AccountStatusModel.Error)
        }
    }

    private fun ThemeConfiguration.toColorScheme(): ProfileColorScheme =
        if (isDynamicColorsEnabled && themeUseCases.isDynamicColorSupported()) {
            ProfileColorScheme.DYNAMIC_COLORS
        } else {
            contrast.toColorScheme()
        }

    private data class BibleRow(
        val name: String?,
        val downloadProgress: Float?,
    )

    private data class RemoteConfigs(
        val isInstagramVisible: Boolean,
        val shouldShowDonate: Boolean,
    )

    private data class ThemeConfiguration(
        val theme: Theme,
        val contrast: ContrastType,
        val isDynamicColorsEnabled: Boolean,
    )

    private fun ContrastType.toColorScheme(): ProfileColorScheme = when (this) {
        ContrastType.Standard -> ProfileColorScheme.STANDARD_CONTRAST
        ContrastType.Medium -> ProfileColorScheme.MEDIUM_CONTRAST
        ContrastType.High -> ProfileColorScheme.HIGH_CONTRAST
    }
}
