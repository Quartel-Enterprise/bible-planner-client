package com.quare.bibleplanner.feature.profile.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.books.domain.usecase.CalculateBibleProgressUseCase
import com.quare.bibleplanner.core.inappupdate.domain.UpdatePromptSource
import com.quare.bibleplanner.core.inappupdate.domain.model.UpdateAvailability
import com.quare.bibleplanner.core.inappupdate.domain.usecase.CheckForUpdate
import com.quare.bibleplanner.core.inappupdate.domain.usecase.ShowUpdatePrompt
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.legal.LegalPage
import com.quare.bibleplanner.core.model.route.AccountDetailsNavRoute
import com.quare.bibleplanner.core.model.route.AnnotationsNavRoute
import com.quare.bibleplanner.core.model.route.AppLanguageNavRoute
import com.quare.bibleplanner.core.model.route.BibleVersionSelectorRoute
import com.quare.bibleplanner.core.model.route.ConnectWatchNavRoute
import com.quare.bibleplanner.core.model.route.ConnectionTroubleNavRoute
import com.quare.bibleplanner.core.model.route.ContactSupportNavRoute
import com.quare.bibleplanner.core.model.route.DeleteAccountNavRoute
import com.quare.bibleplanner.core.model.route.DeleteAllProgressNavRoute
import com.quare.bibleplanner.core.model.route.DonationNavRoute
import com.quare.bibleplanner.core.model.route.EditPlanStartDateNavRoute
import com.quare.bibleplanner.core.model.route.EditProfileNavRoute
import com.quare.bibleplanner.core.model.route.ExpandedPhotoNavRoute
import com.quare.bibleplanner.core.model.route.LegalDocumentNavRoute
import com.quare.bibleplanner.core.model.route.LoginNavRoute
import com.quare.bibleplanner.core.model.route.LogoutNavRoute
import com.quare.bibleplanner.core.model.route.MobileAppNavRoute
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.model.route.ReadingReminderNavRoute
import com.quare.bibleplanner.core.model.route.ReleaseNotesNavRoute
import com.quare.bibleplanner.core.model.route.StudySuggestionNavRoute
import com.quare.bibleplanner.core.model.route.SubscriptionDetailsNavRoute
import com.quare.bibleplanner.core.model.route.TesterToolsNavRoute
import com.quare.bibleplanner.core.model.route.ThemeNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.ads.domain.service.AdsConsentService
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.billing.domain.model.PaymentFailedSource
import com.quare.bibleplanner.core.provider.billing.mapper.toPaymentFailedParams
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.provider.platform.domain.model.RatingStore
import com.quare.bibleplanner.core.provider.platform.domain.usecase.GetAppReviewLinkUseCase
import com.quare.bibleplanner.feature.profile.domain.usecase.GetInstagramUrlUseCase
import com.quare.bibleplanner.feature.profile.presentation.factory.ProfileUiStateFactory
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileMessage
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileOptionItemType
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileUiAction
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileUiAction.OpenLink
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileUiEvent
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import software.quare.connectivity.IsConnected
import software.quare.loadable.valueOrNull
import kotlin.time.Duration.Companion.seconds

class ProfileViewModel internal constructor(
    private val calculateBibleProgress: CalculateBibleProgressUseCase,
    private val getInstagramUrl: GetInstagramUrlUseCase,
    private val getAppReviewLink: GetAppReviewLinkUseCase,
    private val platform: Platform,
    private val isConnected: IsConnected,
    private val checkForUpdate: CheckForUpdate,
    private val showUpdatePrompt: ShowUpdatePrompt,
    private val adsConsentService: AdsConsentService,
    private val navigator: Navigator,
    uiStateFactory: ProfileUiStateFactory,
    trackEvent: TrackEvent,
) : TrackedViewModel<ProfileUiEvent>(trackEvent) {
    val uiAction: SharedFlow<ProfileUiAction>
        field = MutableSharedFlow<ProfileUiAction>()
    private val isCheckingForUpdate = MutableStateFlow(false)
    private val isRatingStoreChooserVisible = MutableStateFlow(false)
    private val externalActionJobs = mutableMapOf<ProfileOptionItemType, Job>()
    private val linkRepeatGuard = 1.seconds

    // Why: the state is sent again for anything that changes, and the same warning is one impression.
    private var shownFailedPaymentTimestamp: Long? = null
    private val privacyOptionsRepeatGuard = 5.seconds
    val uiState: StateFlow<ProfileUiState> = flow {
        val reducedState = combine(
            uiStateFactory.create(initialState = uiState.value),
            isCheckingForUpdate,
            isRatingStoreChooserVisible,
        ) { state, checking, isChooserVisible ->
            state.copy(
                isCheckingForUpdate = checking,
                isRatingStoreChooserVisible = isChooserVisible,
            )
        }
        emitAll(reducedState.onEach(::trackFailedPaymentShown))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = uiStateFactory.createInitialState(),
    )

    // Why: SwiftUI can't collect a Flow; it observes the screen through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<ProfileUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<ProfileUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    override fun handleEvent(event: ProfileUiEvent) {
        when (event) {
            is ProfileUiEvent.OnItemClick -> {
                when (event.type) {
                    ProfileOptionItemType.THEME -> goToRoute(ThemeNavRoute)

                    ProfileOptionItemType.APP_LANGUAGE -> goToRoute(AppLanguageNavRoute)

                    ProfileOptionItemType.STUDY_SUGGESTION -> goToRoute(StudySuggestionNavRoute)

                    ProfileOptionItemType.PRIVACY_POLICY -> openLegalPage(
                        type = event.type,
                        page = LegalPage.PRIVACY_POLICY,
                    )

                    ProfileOptionItemType.TERMS -> openLegalPage(
                        type = event.type,
                        page = LegalPage.TERMS_OF_SERVICE,
                    )

                    ProfileOptionItemType.PRIVACY_OPTIONS -> privacyOptionsClick()

                    ProfileOptionItemType.BECOME_PRO ->
                        goToRoute(PaywallNavRoute(PaywallEntrySource.PROFILE_MENU))

                    ProfileOptionItemType.INSTAGRAM -> openLink(event.type, getInstagramUrl())

                    ProfileOptionItemType.EDIT_PLAN_START_DAY -> goToRoute(EditPlanStartDateNavRoute)

                    ProfileOptionItemType.READING_REMINDER -> goToRoute(ReadingReminderNavRoute)

                    ProfileOptionItemType.DELETE_PROGRESS -> deleteProgressClick()

                    ProfileOptionItemType.DELETE_ACCOUNT -> {
                        navigateIfOnline(
                            route = DeleteAccountNavRoute,
                            offlineMessage = ProfileMessage.DELETE_ACCOUNT_REQUIRES_INTERNET,
                        )
                    }

                    ProfileOptionItemType.DONATE -> goToRoute(DonationNavRoute)

                    ProfileOptionItemType.RELEASE_NOTES -> goToRoute(ReleaseNotesNavRoute)

                    ProfileOptionItemType.BIBLE_VERSION -> goToRoute(BibleVersionSelectorRoute)

                    ProfileOptionItemType.CONTACT_SUPPORT -> goToRoute(ContactSupportNavRoute)

                    ProfileOptionItemType.RATE_APP -> rateAppClick()

                    ProfileOptionItemType.CHECK_FOR_UPDATE -> checkForUpdateClick()

                    ProfileOptionItemType.ANNOTATIONS -> goToRoute(AnnotationsNavRoute)

                    ProfileOptionItemType.GET_MOBILE_APP -> goToRoute(MobileAppNavRoute)

                    ProfileOptionItemType.CONNECT_WATCH -> goToRoute(ConnectWatchNavRoute)

                    ProfileOptionItemType.CONNECTION -> connectionClick()
                }
            }

            is ProfileUiEvent.OnRatingStoreClick -> ratingStoreClick(event.store)

            ProfileUiEvent.OnRatingStoreChooserDismiss -> ratingStoreChooserDismiss()

            ProfileUiEvent.OnProCardClick -> goToRoute(SubscriptionDetailsNavRoute)

            ProfileUiEvent.OnAccountCardClick -> goToRoute(AccountDetailsNavRoute)

            ProfileUiEvent.OnEditProfileClick -> goToRoute(EditProfileNavRoute)

            ProfileUiEvent.OnAvatarClick -> goToRoute(ExpandedPhotoNavRoute)

            ProfileUiEvent.OnLoginClick -> {
                navigateIfOnline(
                    route = LoginNavRoute(notifyResultViaSnackbar = false),
                    offlineMessage = ProfileMessage.LOGIN_REQUIRES_INTERNET,
                )
            }

            ProfileUiEvent.OnTesterToolsClick -> goToRoute(TesterToolsNavRoute)

            ProfileUiEvent.OnLogoutClick -> {
                navigateIfOnline(
                    route = LogoutNavRoute,
                    offlineMessage = ProfileMessage.LOGOUT_REQUIRES_INTERNET,
                )
            }
        }
    }

    private fun trackFailedPaymentShown(state: ProfileUiState) {
        // Why: the Windows app doesn't draw the warning yet.
        if (state.isProCardVisible.valueOrNull() != true || platform == Platform.Desktop.Windows) return
        val status = state.subscriptionStatus.valueOrNull() ?: return
        val detectedTimestamp = status.failedPayment?.detectedTimestamp ?: return
        if (detectedTimestamp == shownFailedPaymentTimestamp) return
        shownFailedPaymentTimestamp = detectedTimestamp
        trackEvent(
            name = AnalyticsEventNames.PAYMENT_FAILED_WARNING_SHOWN,
            params = status.toPaymentFailedParams(PaymentFailedSource.PROFILE),
        )
    }

    // Why: the web has no store of its own, so it asks which of the apps' stores to open.
    private fun rateAppClick() {
        if (platform == Platform.Web) {
            isRatingStoreChooserVisible.value = true
        } else {
            openLink(ProfileOptionItemType.RATE_APP, getAppReviewLink())
        }
    }

    private fun ratingStoreClick(store: RatingStore) {
        // Why: a second click while the chooser closes would open the store, and be tracked, twice.
        if (!isRatingStoreChooserVisible.getAndUpdate { false }) return
        trackEvent(
            name = AnalyticsEventNames.RATE_APP_STORE_CLICKED,
            params = mapOf(AnalyticsParams.STORE to store.name.lowercase()),
        )
        viewModelScope.launch { uiAction.emit(OpenLink(getAppReviewLink(store))) }
    }

    private fun ratingStoreChooserDismiss() {
        if (!isRatingStoreChooserVisible.getAndUpdate { false }) return
        trackEvent(
            name = AnalyticsEventNames.RATE_APP_STORE_DISMISSED,
            params = emptyMap(),
        )
    }

    private fun checkForUpdateClick() {
        if (isCheckingForUpdate.value) return
        isCheckingForUpdate.value = true
        viewModelScope.launch {
            val availability = checkForUpdate()
            isCheckingForUpdate.value = false
            when (availability) {
                is UpdateAvailability.Pending -> showUpdatePrompt(
                    availability = availability,
                    source = UpdatePromptSource.MANUAL,
                )

                UpdateAvailability.NotAvailable ->
                    uiAction.emit(ProfileUiAction.ShowSnackbar(ProfileMessage.UP_TO_DATE))

                UpdateAvailability.CheckFailed ->
                    uiAction.emit(ProfileUiAction.ShowSnackbar(ProfileMessage.UPDATE_CHECK_FAILED))
            }
        }
    }

    private fun privacyOptionsClick() {
        launchExternalAction(ProfileOptionItemType.PRIVACY_OPTIONS) {
            val form = viewModelScope.launch { adsConsentService.showPrivacyOptions() }
            /*
             * Why: once up, the form covers the row; the timeout keeps a form that never reports back (its activity
             * recreated meanwhile) from leaving the row ignored until the screen is gone.
             */
            withTimeoutOrNull(privacyOptionsRepeatGuard) { form.join() }
        }
    }

    // Why: the back stack already drops a second confirmation, but a second "nothing to delete" message would show.
    private fun deleteProgressClick() {
        launchExternalAction(ProfileOptionItemType.DELETE_PROGRESS) {
            val progress = calculateBibleProgress().first()
            if (progress > 0) {
                navigator.navigate(DeleteAllProgressNavRoute)
            } else {
                uiAction.emit(ProfileUiAction.ShowNoProgressToDelete)
            }
        }
    }

    private fun navigateIfOnline(
        route: NavKey,
        offlineMessage: ProfileMessage,
    ) {
        viewModelScope.launch {
            if (isConnected()) {
                navigator.navigate(route)
            } else {
                uiAction.emit(ProfileUiAction.ShowSnackbar(offlineMessage))
            }
        }
    }

    // Why: the trouble may end as the row is tapped, and then there is nothing to explain.
    private fun connectionClick() {
        val cause = uiState.value.connectionTrouble ?: return
        goToRoute(ConnectionTroubleNavRoute(causeName = cause.name))
    }

    private fun goToRoute(route: NavKey) {
        navigator.navigate(route)
    }

    // Why: the app draws the legal texts itself; the web opens the site's pages in another tab.
    private fun openLegalPage(
        type: ProfileOptionItemType,
        page: LegalPage,
    ) {
        if (platform == Platform.Web) {
            openLink(
                type = type,
                url = page.url,
            )
        } else {
            goToRoute(
                LegalDocumentNavRoute(
                    page = page,
                    anchor = null,
                ),
            )
        }
    }

    /*
     * Why: the browser opens a moment after the tap, so a double tap would otherwise open the page twice; repeats
     * within a short window are ignored.
     */
    private fun openLink(
        type: ProfileOptionItemType,
        url: String,
    ) {
        launchExternalAction(type) {
            uiAction.emit(OpenLink(url))
            delay(linkRepeatGuard)
        }
    }

    /*
     * Why: these rows open something above the profile (a page, the consent form, a dialog) only after suspending,
     * so a second tap on the same row meanwhile is ignored instead of opening it twice.
     */
    private fun launchExternalAction(
        type: ProfileOptionItemType,
        action: suspend () -> Unit,
    ) {
        if (externalActionJobs[type]?.isActive == true) return
        externalActionJobs[type] = viewModelScope.launch { action() }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
