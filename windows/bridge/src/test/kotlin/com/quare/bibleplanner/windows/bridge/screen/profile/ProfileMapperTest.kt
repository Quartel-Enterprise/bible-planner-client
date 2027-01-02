package com.quare.bibleplanner.windows.bridge.screen.profile

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.core.preferences.studysuggestion.domain.model.StudySuggestionMode
import com.quare.bibleplanner.core.preferences.studysuggestion.domain.model.StudySuggestionSettingsModel
import com.quare.bibleplanner.core.profile.domain.model.AvatarSource
import com.quare.bibleplanner.core.profile.domain.model.UserProfile
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderSettingsModel
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.profile.domain.model.AccountStatusModel
import com.quare.bibleplanner.feature.profile.presentation.model.AnnotationsSummaryModel
import com.quare.bibleplanner.feature.profile.presentation.model.OtherVersionAnnotationCountModel
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileMessage
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileOptionItemType
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileUiAction
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileUiEvent
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileUiState
import com.quare.bibleplanner.windows.bridge.screen.connection.ConnectionCause
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import software.quare.loadable.Loadable
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ProfileMapperTest {
    private val mapper = ProfileMapper()
    private val today = LocalDate.parse("2026-12-26")
    private val startDate = LocalDate.parse("2026-01-05")
    private val photoUrl = "https://example.com/ana.png"
    private val proStatus = SubscriptionStatus.Pro(
        planType = ProPlanType.ANNUAL,
        productIdentifier = "pro_annual",
        purchaseTimestamp = null,
        expirationTimestamp = null,
        willRenew = true,
        store = null,
        managementUrl = null,
        failedPayment = null,
    )

    @Test
    fun `GIVEN a profile that loads WHEN mapping the state THEN each value is null and there is no Instagram`() {
        // Given
        val state = state()

        // When
        val mapped = mapper.mapState(state)

        // Then
        assertEquals(
            ProfileState(
                account = accountWithoutProfile(AccountStatus.Loading),
                canBecomePro = false,
                isPro = false,
                canDonate = false,
                annotations = null,
                theme = null,
                locale = null,
                bibleVersion = null,
                downloadProgress = null,
                startDate = null,
                today = today,
                readingReminder = null,
                studySuggestion = null,
                hasInstagram = false,
                appVersion = "2.17.0",
                isCheckingForUpdate = false,
                connectionTrouble = null,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a loaded profile WHEN mapping the state THEN has each value`() {
        // Given
        val state = state().copy(
            subscriptionStatus = Loadable.Loaded(SubscriptionStatus.Free),
            isProCardVisible = Loadable.Loaded(true),
            annotationsSummary = Loadable.Loaded(
                AnnotationsSummaryModel(
                    highlightCount = 2,
                    savedCount = 1,
                    noteCount = 3,
                    otherVersions = listOf(
                        OtherVersionAnnotationCountModel(
                            versionAbbreviation = "NAA",
                            count = 4,
                        ),
                    ),
                ),
            ),
            theme = Loadable.Loaded(Theme.DARK),
            selectedLanguage = Loadable.Loaded(Language.PORTUGUESE_BRAZIL),
            bibleVersionName = Loadable.Loaded("A version"),
            bibleDownloadProgress = Loadable.Loaded(0.5f),
            planStartDate = Loadable.Loaded(startDate),
            readingReminder = Loadable.Loaded(
                ReadingReminderSettingsModel(
                    isEnabled = true,
                    time = LocalTime.parse("08:30"),
                ),
            ),
            studySuggestion = Loadable.Loaded(
                StudySuggestionSettingsModel(
                    isEnabled = true,
                    mode = StudySuggestionMode.DIALOG,
                ),
            ),
            shouldShowDonateOption = Loadable.Loaded(true),
            isInstagramLinkVisible = Loadable.Loaded(true),
        )

        // When
        val mapped = mapper.mapState(state)

        // Then
        assertEquals(
            ProfileState(
                account = accountWithoutProfile(AccountStatus.Loading),
                canBecomePro = true,
                isPro = false,
                canDonate = false,
                annotations = AnnotationsSummaryState(
                    highlightCount = 2,
                    savedCount = 1,
                    noteCount = 3,
                    otherVersions = listOf(
                        OtherVersionCountState(
                            abbreviation = "NAA",
                            count = 4,
                        ),
                    ),
                ),
                theme = Theme.DARK,
                locale = "pt-BR",
                bibleVersion = "A version",
                downloadProgress = 0.5f,
                startDate = startDate,
                today = today,
                readingReminder = ReminderSummaryState(
                    isOn = true,
                    time = LocalTime.parse("08:30"),
                ),
                studySuggestion = StudySuggestionSummary.Dialog,
                hasInstagram = true,
                appVersion = "2.17.0",
                isCheckingForUpdate = false,
                connectionTrouble = null,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN the Pro card shown WHEN mapping each subscription THEN only one known to be free can become Pro`() {
        // Given
        val states = listOf(
            Loadable.Loaded(SubscriptionStatus.Free),
            Loadable.Loaded(proStatus),
            Loadable.Loaded(null),
            Loadable.Loading,
        ).map { subscriptionStatus ->
            state().copy(
                subscriptionStatus = subscriptionStatus,
                isProCardVisible = Loadable.Loaded(true),
            )
        }

        // When
        val canBecomePro = states.map { state -> mapper.mapState(state).canBecomePro }

        // Then
        assertEquals(listOf(true, false, false, false), canBecomePro)
    }

    @Test
    fun `GIVEN a free subscription WHEN mapping a Pro card hidden or that loads THEN can not become Pro`() {
        // Given
        val states = listOf(Loadable.Loaded(false), Loadable.Loading).map { isProCardVisible ->
            state().copy(
                subscriptionStatus = Loadable.Loaded(SubscriptionStatus.Free),
                isProCardVisible = isProCardVisible,
            )
        }

        // When
        val canBecomePro = states.map { state -> mapper.mapState(state).canBecomePro }

        // Then
        assertEquals(listOf(false, false), canBecomePro)
    }

    @Test
    fun `GIVEN the Pro card shown WHEN mapping each subscription THEN only one known to be Pro is Pro`() {
        // Given
        val states = listOf(
            Loadable.Loaded(proStatus),
            Loadable.Loaded(SubscriptionStatus.Free),
            Loadable.Loaded(null),
            Loadable.Loading,
        ).map { subscriptionStatus ->
            state().copy(
                subscriptionStatus = subscriptionStatus,
                isProCardVisible = Loadable.Loaded(true),
            )
        }

        // When
        val isPro = states.map { state -> mapper.mapState(state).isPro }

        // Then
        assertEquals(listOf(true, false, false, false), isPro)
    }

    @Test
    fun `GIVEN a Pro subscription WHEN mapping a Pro card hidden or that loads THEN is not Pro`() {
        // Given
        val states = listOf(Loadable.Loaded(false), Loadable.Loading).map { isProCardVisible ->
            state().copy(
                subscriptionStatus = Loadable.Loaded(proStatus),
                isProCardVisible = isProCardVisible,
            )
        }

        // When
        val isPro = states.map { state -> mapper.mapState(state).isPro }

        // Then
        assertEquals(listOf(false, false), isPro)
    }

    @Test
    fun `GIVEN the donations shown and hidden and loading WHEN mapping the state THEN can never donate`() {
        // Given
        val states = listOf(
            Loadable.Loaded(true),
            Loadable.Loaded(false),
            Loadable.Loading,
        ).map { shouldShowDonateOption -> state().copy(shouldShowDonateOption = shouldShowDonateOption) }

        // When
        val canDonate = states.map { state -> mapper.mapState(state).canDonate }

        // Then
        assertEquals(listOf(false, false, false), canDonate)
    }

    @Test
    fun `GIVEN no download running WHEN mapping the state THEN there is no progress`() {
        // Given
        val state = state().copy(bibleDownloadProgress = Loadable.Loaded(null))

        // When
        val progress = mapper.mapState(state).downloadProgress

        // Then
        assertEquals(null, progress)
    }

    @Test
    fun `GIVEN Instagram known to be hidden WHEN mapping the state THEN it is not shown`() {
        // Given
        val state = state().copy(isInstagramLinkVisible = Loadable.Loaded(false))

        // When
        val hasInstagram = mapper.mapState(state).hasInstagram

        // Then
        assertEquals(false, hasInstagram)
    }

    @Test
    fun `GIVEN the reminder off WHEN mapping the state THEN it is off and keeps its time`() {
        // Given
        val state = state().copy(
            readingReminder = Loadable.Loaded(
                ReadingReminderSettingsModel(
                    isEnabled = false,
                    time = LocalTime.parse("21:05"),
                ),
            ),
        )

        // When
        val reminder = mapper.mapState(state).readingReminder

        // Then
        assertEquals(
            ReminderSummaryState(
                isOn = false,
                time = LocalTime.parse("21:05"),
            ),
            reminder,
        )
    }

    @Test
    fun `GIVEN the suggestion on and off in each mode WHEN mapping the state THEN it is off whatever its mode`() {
        // Given
        val states = listOf(
            true to StudySuggestionMode.DIALOG,
            true to StudySuggestionMode.BANNER,
            false to StudySuggestionMode.DIALOG,
            false to StudySuggestionMode.BANNER,
        ).map { (isEnabled, mode) ->
            state().copy(
                studySuggestion = Loadable.Loaded(
                    StudySuggestionSettingsModel(
                        isEnabled = isEnabled,
                        mode = mode,
                    ),
                ),
            )
        }

        // When
        val suggestions = states.map { state -> mapper.mapState(state).studySuggestion }

        // Then
        assertEquals(
            listOf<StudySuggestionSummary?>(
                StudySuggestionSummary.Dialog,
                StudySuggestionSummary.Banner,
                StudySuggestionSummary.Off,
                StudySuggestionSummary.Off,
            ),
            suggestions,
        )
    }

    @Test
    fun `GIVEN nobody logged in WHEN mapping the account THEN has only its status`() {
        // Given
        val accounts = listOf(
            AccountStatusModel.Loading,
            AccountStatusModel.LoggedOut,
            AccountStatusModel.Error,
        )

        // When
        val mapped = accounts.map(::mapAccount)

        // Then
        assertEquals(
            listOf(
                accountWithoutProfile(AccountStatus.Loading),
                accountWithoutProfile(AccountStatus.LoggedOut),
                accountWithoutProfile(AccountStatus.Error),
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN someone logged in WHEN mapping the account THEN has their name and email and photo`() {
        // Given
        val account = loggedIn()

        // When
        val mapped = mapAccount(account)

        // Then
        assertEquals(
            AccountState(
                status = AccountStatus.LoggedIn,
                name = "Ana",
                email = "ana@example.com",
                photoUrl = photoUrl,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a missing or blank name WHEN mapping the account THEN there is no name`() {
        // Given
        val accounts = listOf(null, "", "  ").map { name -> loggedIn(displayName = name) }

        // When
        val names = accounts.map { account -> mapAccount(account).name }

        // Then
        assertEquals(listOf<String?>(null, null, null), names)
    }

    @Test
    fun `GIVEN a photo pending to upload or none WHEN mapping the account THEN has its bytes or no address`() {
        // Given
        val accounts = listOf(
            AvatarSource.Pending(byteArrayOf(1, 2, 3)),
            AvatarSource.None,
        ).map { avatar -> loggedIn(avatar = avatar) }

        // When
        val urls = accounts.map { account -> mapAccount(account).photoUrl }

        // Then
        assertEquals(listOf("data:image/jpeg;base64,AQID", null), urls)
    }

    @Test
    fun `GIVEN every row WHEN mapping its event THEN opens the matching option`() {
        // Given
        val items = ProfileItem.entries

        // When
        val events = items.associateWith { item -> mapper.mapEvent(ProfileEvent.Open(item)) }

        // Then
        assertEquals(
            mapOf<ProfileItem, ProfileUiEvent>(
                ProfileItem.Connection to ProfileUiEvent.OnItemClick(ProfileOptionItemType.CONNECTION),
                ProfileItem.BecomePro to ProfileUiEvent.OnItemClick(ProfileOptionItemType.BECOME_PRO),
                ProfileItem.Donate to ProfileUiEvent.OnItemClick(ProfileOptionItemType.DONATE),
                ProfileItem.Annotations to ProfileUiEvent.OnItemClick(ProfileOptionItemType.ANNOTATIONS),
                ProfileItem.Theme to ProfileUiEvent.OnItemClick(ProfileOptionItemType.THEME),
                ProfileItem.Language to ProfileUiEvent.OnItemClick(ProfileOptionItemType.APP_LANGUAGE),
                ProfileItem.BibleVersion to ProfileUiEvent.OnItemClick(ProfileOptionItemType.BIBLE_VERSION),
                ProfileItem.StartDate to ProfileUiEvent.OnItemClick(ProfileOptionItemType.EDIT_PLAN_START_DAY),
                ProfileItem.StudySuggestion to ProfileUiEvent.OnItemClick(ProfileOptionItemType.STUDY_SUGGESTION),
                ProfileItem.ReadingReminder to ProfileUiEvent.OnItemClick(ProfileOptionItemType.READING_REMINDER),
                ProfileItem.DeleteProgress to ProfileUiEvent.OnItemClick(ProfileOptionItemType.DELETE_PROGRESS),
                ProfileItem.DeleteAccount to ProfileUiEvent.OnItemClick(ProfileOptionItemType.DELETE_ACCOUNT),
                ProfileItem.Instagram to ProfileUiEvent.OnItemClick(ProfileOptionItemType.INSTAGRAM),
                ProfileItem.Watch to ProfileUiEvent.OnItemClick(ProfileOptionItemType.CONNECT_WATCH),
                ProfileItem.MobileApp to ProfileUiEvent.OnItemClick(ProfileOptionItemType.GET_MOBILE_APP),
                ProfileItem.Support to ProfileUiEvent.OnItemClick(ProfileOptionItemType.CONTACT_SUPPORT),
                ProfileItem.RateApp to ProfileUiEvent.OnItemClick(ProfileOptionItemType.RATE_APP),
                ProfileItem.ReleaseNotes to ProfileUiEvent.OnItemClick(ProfileOptionItemType.RELEASE_NOTES),
                ProfileItem.CheckForUpdate to ProfileUiEvent.OnItemClick(ProfileOptionItemType.CHECK_FOR_UPDATE),
                ProfileItem.Privacy to ProfileUiEvent.OnItemClick(ProfileOptionItemType.PRIVACY_POLICY),
                ProfileItem.Terms to ProfileUiEvent.OnItemClick(ProfileOptionItemType.TERMS),
            ),
            events,
        )
    }

    @Test
    fun `GIVEN the login and the logout WHEN mapping their events THEN each asks for its own`() {
        // Given
        val events = listOf(ProfileEvent.Login, ProfileEvent.Logout)

        // When
        val mapped = events.map(mapper::mapEvent)

        // Then
        assertEquals(listOf<ProfileUiEvent>(ProfileUiEvent.OnLoginClick, ProfileUiEvent.OnLogoutClick), mapped)
    }

    @Test
    fun `GIVEN the account and its edition and its photo WHEN mapping their events THEN each opens its own`() {
        // Given
        val events = listOf(ProfileEvent.OpenAccount, ProfileEvent.Edit, ProfileEvent.OpenPhoto)

        // When
        val mapped = events.map(mapper::mapEvent)

        // Then
        assertEquals(
            listOf<ProfileUiEvent>(
                ProfileUiEvent.OnAccountCardClick,
                ProfileUiEvent.OnEditProfileClick,
                ProfileUiEvent.OnAvatarClick,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN the subscription WHEN mapping its event THEN is a click on the Pro card`() {
        // Given
        val event = ProfileEvent.OpenSubscription

        // When
        val mapped = mapper.mapEvent(event)

        // Then
        assertEquals(ProfileUiEvent.OnProCardClick, mapped)
    }

    @Test
    fun `GIVEN a link WHEN mapping the action THEN crosses with its address`() {
        // Given
        val action = ProfileUiAction.OpenLink("https://example.com")

        // When
        val mapped = mapper.mapActionOrNull(action)

        // Then
        assertEquals(ProfileAction.OpenLink("https://example.com"), mapped)
    }

    @Test
    fun `GIVEN the messages of the rows this app has WHEN mapping the actions THEN cross as notices`() {
        // Given
        val actions = listOf(
            ProfileUiAction.ShowNoProgressToDelete,
            ProfileUiAction.ShowSnackbar(ProfileMessage.LOGIN_REQUIRES_INTERNET),
            ProfileUiAction.ShowSnackbar(ProfileMessage.LOGOUT_REQUIRES_INTERNET),
            ProfileUiAction.ShowSnackbar(ProfileMessage.DELETE_ACCOUNT_REQUIRES_INTERNET),
            ProfileUiAction.ShowSnackbar(ProfileMessage.UP_TO_DATE),
            ProfileUiAction.ShowSnackbar(ProfileMessage.UPDATE_CHECK_FAILED),
        )

        // When
        val mapped = actions.map(mapper::mapActionOrNull)

        // Then
        assertEquals(
            listOf<ProfileAction?>(
                ProfileAction.Notify(ProfileNotice.NoProgressToDelete),
                ProfileAction.Notify(ProfileNotice.LoginRequiresInternet),
                ProfileAction.Notify(ProfileNotice.LogoutRequiresInternet),
                ProfileAction.Notify(ProfileNotice.DeleteAccountRequiresInternet),
                ProfileAction.Notify(ProfileNotice.UpToDate),
                ProfileAction.Notify(ProfileNotice.UpdateCheckFailed),
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN the action of a row this app does not have WHEN mapping it THEN gives nothing`() {
        // Given
        val action = ProfileUiAction.Copy("2.17.0")

        // When
        val mapped = mapper.mapActionOrNull(action)

        // Then
        assertEquals(null, mapped)
    }

    @Test
    fun `GIVEN a connection in trouble WHEN mapping the state THEN names its cause`() {
        // Given
        val state = state().copy(connectionTrouble = ConnectionFailureCause.SERVER)

        // When
        val connectionTrouble = mapper.mapState(state).connectionTrouble

        // Then
        assertEquals(ConnectionCause.Server, connectionTrouble)
    }

    private fun mapAccount(account: AccountStatusModel): AccountState =
        mapper.mapState(state(accountStatusModel = account)).account

    private fun accountWithoutProfile(status: AccountStatus): AccountState = AccountState(
        status = status,
        name = null,
        email = null,
        photoUrl = null,
    )

    private fun loggedIn(
        displayName: String? = "Ana",
        avatar: AvatarSource = AvatarSource.Remote(photoUrl),
    ): AccountStatusModel = AccountStatusModel.LoggedIn(
        UserProfile(
            userId = "user-1",
            displayName = displayName,
            email = "ana@example.com",
            avatar = avatar,
            hasVisiblePhoto = avatar != AvatarSource.None,
            hasProviderPhoto = false,
            isUsingProviderPhoto = false,
            provider = "google",
        ),
    )

    private fun state(accountStatusModel: AccountStatusModel = AccountStatusModel.Loading): ProfileUiState =
        ProfileUiState(
            accountStatusModel = accountStatusModel,
            subscriptionStatus = Loadable.Loading,
            isProCardVisible = Loadable.Loading,
            shouldShowDonateOption = Loadable.Loading,
            isInstagramLinkVisible = Loadable.Loading,
            theme = Loadable.Loading,
            colorScheme = Loadable.Loading,
            selectedLanguage = Loadable.Loading,
            bibleVersionName = Loadable.Loading,
            bibleDownloadProgress = Loadable.Loading,
            planStartDate = Loadable.Loading,
            readingReminder = Loadable.Loading,
            isReadingReminderRowVisible = false,
            studySuggestion = Loadable.Loading,
            annotationsSummary = Loadable.Loading,
            currentDate = today,
            appVersion = "2.17.0",
            isUpdateRowVisible = false,
            isCheckingForUpdate = false,
            isPrivacyOptionsVisible = false,
            isRatingStoreChooserVisible = false,
            isMobileAppRowVisible = false,
            isTestSignInAvailable = false,
            connectionTrouble = null,
        )
}
