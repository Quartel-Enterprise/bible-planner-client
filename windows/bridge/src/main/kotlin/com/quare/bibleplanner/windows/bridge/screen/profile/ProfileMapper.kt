package com.quare.bibleplanner.windows.bridge.screen.profile

import com.quare.bibleplanner.core.preferences.studysuggestion.domain.model.StudySuggestionMode
import com.quare.bibleplanner.core.preferences.studysuggestion.domain.model.StudySuggestionSettingsModel
import com.quare.bibleplanner.core.profile.domain.model.displayNameOrNull
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.utils.locale.toLocaleTag
import com.quare.bibleplanner.feature.profile.domain.model.AccountStatusModel
import com.quare.bibleplanner.feature.profile.presentation.model.AnnotationsSummaryModel
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileMessage
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileOptionItemType
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileUiAction
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileUiEvent
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileUiState
import com.quare.bibleplanner.windows.bridge.screen.connection.toState
import software.quare.loadable.valueOrNull

internal class ProfileMapper {
    fun mapState(state: ProfileUiState): ProfileState = ProfileState(
        account = mapAccount(state.accountStatusModel),
        canBecomePro = state.isProCardVisible.valueOrNull() == true &&
            state.subscriptionStatus.valueOrNull().let { status ->
                // Why: the Windows app doesn't tell about a failed payment yet, so its end reads as any other.
                status is SubscriptionStatus.Free || status is SubscriptionStatus.EndedByFailedPayment
            },
        isPro = state.isProCardVisible.valueOrNull() == true &&
            state.subscriptionStatus.valueOrNull() is SubscriptionStatus.Pro,
        /*
         * Why: whatever the remote config says. The Microsoft Store only takes donations through a payment API it
         * accepts (policy 10.8.2), and these are addresses to copy. The donation dialogs stay, with nothing that opens
         * them, so the option comes back here once there is a way to pay that it takes.
         */
        canDonate = false,
        annotations = state.annotationsSummary.valueOrNull()?.let(::mapAnnotations),
        theme = state.theme.valueOrNull(),
        locale = state.selectedLanguage.valueOrNull()?.toLocaleTag(),
        bibleVersion = state.bibleVersionName.valueOrNull(),
        downloadProgress = state.bibleDownloadProgress.valueOrNull(),
        startDate = state.planStartDate.valueOrNull(),
        today = state.currentDate,
        readingReminder = state.readingReminder.valueOrNull()?.let { settings ->
            ReminderSummaryState(
                isOn = settings.isEnabled,
                time = settings.time,
            )
        },
        studySuggestion = state.studySuggestion.valueOrNull()?.let(::mapStudySuggestion),
        hasInstagram = state.isInstagramLinkVisible.valueOrNull() == true,
        appVersion = state.appVersion,
        isCheckingForUpdate = state.isCheckingForUpdate,
        connectionTrouble = state.connectionTrouble?.toState(),
    )

    fun mapEvent(event: ProfileEvent): ProfileUiEvent = when (event) {
        is ProfileEvent.Open -> ProfileUiEvent.OnItemClick(event.item.toOption())
        ProfileEvent.Login -> ProfileUiEvent.OnLoginClick
        ProfileEvent.Logout -> ProfileUiEvent.OnLogoutClick
        ProfileEvent.OpenAccount -> ProfileUiEvent.OnAccountCardClick
        ProfileEvent.OpenSubscription -> ProfileUiEvent.OnProCardClick
        ProfileEvent.OpenPhoto -> ProfileUiEvent.OnAvatarClick
        ProfileEvent.Edit -> ProfileUiEvent.OnEditProfileClick
    }

    // Why: null for what comes from a row this app doesn't have yet.
    fun mapActionOrNull(action: ProfileUiAction): ProfileAction? = when (action) {
        is ProfileUiAction.OpenLink -> ProfileAction.OpenLink(action.url)
        ProfileUiAction.ShowNoProgressToDelete -> ProfileAction.Notify(ProfileNotice.NoProgressToDelete)
        is ProfileUiAction.ShowSnackbar -> ProfileAction.Notify(action.message.toNotice())
        is ProfileUiAction.Copy -> null
    }

    private fun mapAccount(account: AccountStatusModel): AccountState {
        val profile = (account as? AccountStatusModel.LoggedIn)?.profile
        return AccountState(
            status = when (account) {
                AccountStatusModel.Loading -> AccountStatus.Loading
                AccountStatusModel.LoggedOut -> AccountStatus.LoggedOut
                AccountStatusModel.Error -> AccountStatus.Error
                is AccountStatusModel.LoggedIn -> AccountStatus.LoggedIn
            },
            name = profile?.displayNameOrNull,
            email = profile?.email,
            photoUrl = profile?.avatar?.toPhotoUrl(),
        )
    }

    private fun mapAnnotations(summary: AnnotationsSummaryModel): AnnotationsSummaryState = AnnotationsSummaryState(
        highlightCount = summary.highlightCount,
        savedCount = summary.savedCount,
        noteCount = summary.noteCount,
        otherVersions = summary.otherVersions.map { version ->
            OtherVersionCountState(
                abbreviation = version.versionAbbreviation,
                count = version.count,
            )
        },
    )

    private fun mapStudySuggestion(settings: StudySuggestionSettingsModel): StudySuggestionSummary = when {
        !settings.isEnabled -> StudySuggestionSummary.Off
        settings.mode == StudySuggestionMode.BANNER -> StudySuggestionSummary.Banner
        else -> StudySuggestionSummary.Dialog
    }

    private fun ProfileItem.toOption(): ProfileOptionItemType = when (this) {
        ProfileItem.Connection -> ProfileOptionItemType.CONNECTION
        ProfileItem.BecomePro -> ProfileOptionItemType.BECOME_PRO
        ProfileItem.Donate -> ProfileOptionItemType.DONATE
        ProfileItem.Annotations -> ProfileOptionItemType.ANNOTATIONS
        ProfileItem.Theme -> ProfileOptionItemType.THEME
        ProfileItem.Language -> ProfileOptionItemType.APP_LANGUAGE
        ProfileItem.BibleVersion -> ProfileOptionItemType.BIBLE_VERSION
        ProfileItem.StartDate -> ProfileOptionItemType.EDIT_PLAN_START_DAY
        ProfileItem.StudySuggestion -> ProfileOptionItemType.STUDY_SUGGESTION
        ProfileItem.ReadingReminder -> ProfileOptionItemType.READING_REMINDER
        ProfileItem.DeleteProgress -> ProfileOptionItemType.DELETE_PROGRESS
        ProfileItem.DeleteAccount -> ProfileOptionItemType.DELETE_ACCOUNT
        ProfileItem.Instagram -> ProfileOptionItemType.INSTAGRAM
        ProfileItem.Watch -> ProfileOptionItemType.CONNECT_WATCH
        ProfileItem.MobileApp -> ProfileOptionItemType.GET_MOBILE_APP
        ProfileItem.Support -> ProfileOptionItemType.CONTACT_SUPPORT
        ProfileItem.RateApp -> ProfileOptionItemType.RATE_APP
        ProfileItem.ReleaseNotes -> ProfileOptionItemType.RELEASE_NOTES
        ProfileItem.CheckForUpdate -> ProfileOptionItemType.CHECK_FOR_UPDATE
        ProfileItem.Privacy -> ProfileOptionItemType.PRIVACY_POLICY
        ProfileItem.Terms -> ProfileOptionItemType.TERMS
    }

    private fun ProfileMessage.toNotice(): ProfileNotice = when (this) {
        ProfileMessage.LOGIN_REQUIRES_INTERNET -> ProfileNotice.LoginRequiresInternet
        ProfileMessage.LOGOUT_REQUIRES_INTERNET -> ProfileNotice.LogoutRequiresInternet
        ProfileMessage.DELETE_ACCOUNT_REQUIRES_INTERNET -> ProfileNotice.DeleteAccountRequiresInternet
        ProfileMessage.UP_TO_DATE -> ProfileNotice.UpToDate
        ProfileMessage.UPDATE_CHECK_FAILED -> ProfileNotice.UpdateCheckFailed
    }
}
