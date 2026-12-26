package com.quare.bibleplanner.windows.bridge.screen.account

import com.quare.bibleplanner.core.date.RelativeTime
import com.quare.bibleplanner.core.date.systemTimeZone
import com.quare.bibleplanner.core.devices.domain.model.DeviceFormFactor
import com.quare.bibleplanner.core.profile.domain.model.AvatarSource
import com.quare.bibleplanner.core.profile.domain.model.UserProfile
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.feature.accountdetails.presentation.model.AccountDetailsMessage
import com.quare.bibleplanner.feature.accountdetails.presentation.model.AccountDetailsUiAction
import com.quare.bibleplanner.feature.accountdetails.presentation.model.AccountDetailsUiEvent
import com.quare.bibleplanner.feature.accountdetails.presentation.model.AccountDetailsUiState
import com.quare.bibleplanner.feature.accountdetails.presentation.model.AccountInfo
import com.quare.bibleplanner.feature.accountdetails.presentation.model.DeviceUiModel
import com.quare.bibleplanner.feature.accountdetails.presentation.model.LoginMethod
import com.quare.bibleplanner.feature.accountdetails.presentation.model.RenameDeviceUiAction
import com.quare.bibleplanner.feature.accountdetails.presentation.model.RenameDeviceUiEvent
import com.quare.bibleplanner.feature.deleteaccount.domain.usecase.DeleteAccountPhase
import com.quare.bibleplanner.feature.deleteaccount.presentation.model.DeleteAccountUiAction
import com.quare.bibleplanner.feature.deleteaccount.presentation.model.DeleteAccountUiEvent
import com.quare.bibleplanner.feature.deleteaccount.presentation.model.DeleteAccountUiState
import com.quare.bibleplanner.feature.deleteaccount.presentation.model.DeleteAccountUiStatus
import com.quare.bibleplanner.windows.bridge.screen.dialog.ErrorAction
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import software.quare.loadable.Loadable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

internal class AccountMapperTest {
    private val mapper = AccountMapper(getTimeZone = { TimeZoneContext.System.get("America/Recife") })
    private val phone = DeviceUiModel(
        id = "2",
        name = "Phone",
        formFactor = DeviceFormFactor.PHONE,
        isCurrentDevice = false,
        locationLine = null,
        lastActive = RelativeTime.HoursAgo(5),
        isSigningOut = true,
    )
    private val computer = DeviceUiModel(
        id = "1",
        name = "PC",
        formFactor = DeviceFormFactor.COMPUTER,
        isCurrentDevice = true,
        locationLine = "Recife, Brazil",
        lastActive = RelativeTime.JustNow,
        isSigningOut = false,
    )

    @Test
    fun `GIVEN an account that loads WHEN mapping it THEN only tells that it does`() {
        // Given
        val state = detailsState()

        // When
        val mapped = mapper.mapDetails(state)

        // Then
        assertEquals(emptyDetails.copy(isLoading = true), mapped)
    }

    @Test
    fun `GIVEN nobody logged in WHEN mapping the account THEN has no profile and no info`() {
        // Given
        val state = detailsState(
            profile = Loadable.Loaded(null),
            accountInfo = Loadable.Loaded(null),
        )

        // When
        val mapped = mapper.mapDetails(state)

        // Then
        assertEquals(emptyDetails, mapped)
    }

    @Test
    fun `GIVEN a loaded profile WHEN mapping the account THEN has its name and email and photo`() {
        // Given
        val state = detailsState(profile = Loadable.Loaded(profile()))

        // When
        val mapped = mapper.mapDetails(state)

        // Then
        assertEquals(
            emptyDetails.copy(
                name = "Ana",
                email = "ana@example.com",
                photoUrl = "https://example.com/ana.png",
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a missing or blank name WHEN mapping the account THEN there is no name`() {
        // Given
        val states = listOf(null, "", "  ").map { name ->
            detailsState(profile = Loadable.Loaded(profile(displayName = name)))
        }

        // When
        val names = states.map { state -> mapper.mapDetails(state).name }

        // Then
        assertEquals(listOf<String?>(null, null, null), names)
    }

    @Test
    fun `GIVEN a photo not uploaded yet WHEN mapping the account THEN crosses as its bytes`() {
        // Given
        val avatar = AvatarSource.Pending(byteArrayOf(1, 2, 3))
        val state = detailsState(profile = Loadable.Loaded(profile(avatar = avatar)))

        // When
        val photoUrl = mapper.mapDetails(state).photoUrl

        // Then
        assertEquals("data:image/jpeg;base64,AQID", photoUrl)
    }

    @Test
    fun `GIVEN instants of the next day in UTC WHEN mapping the info THEN are of the day and time of the zone`() {
        // Given
        val state = detailsState(
            accountInfo = info(
                lastSignInAt = Instant.parse("2099-01-06T01:30:45.123Z"),
                createdAt = Instant.parse("2026-01-06T02:00:00Z"),
            ),
        )

        // When
        val info = mapper.mapDetails(state).info

        // Then
        assertEquals(
            AccountInfoState(
                loginMethod = LoginMethod.GOOGLE,
                lastLoginDay = RelativeTimeState(
                    kind = RelativeTimeKind.OnDate,
                    count = null,
                    date = LocalDate.parse("2099-01-05"),
                ),
                lastLoginTime = LocalTime(
                    hour = 22,
                    minute = 30,
                ),
                createdOn = LocalDate.parse("2026-01-05"),
            ),
            info,
        )
    }

    @Test
    fun `GIVEN logins of today and yesterday WHEN mapping the info THEN are relative to today`() {
        // Given
        val timeZone = systemTimeZone
        val systemMapper = AccountMapper(getTimeZone = { timeZone })
        val today = Clock.System
            .now()
            .toLocalDateTime(timeZone)
            .date
        val states = listOf(today, today.minus(1, DateTimeUnit.DAY)).map { day ->
            detailsState(accountInfo = info(lastSignInAt = day.atStartOfDayIn(timeZone) + 12.hours))
        }

        // When
        val kinds = states.map { state ->
            systemMapper
                .mapDetails(state)
                .info
                ?.lastLoginDay
                ?.kind
        }

        // Then
        assertEquals(listOf<RelativeTimeKind?>(RelativeTimeKind.Today, RelativeTimeKind.Yesterday), kinds)
    }

    @Test
    fun `GIVEN unknown login and creation WHEN mapping the info THEN has only the login method`() {
        // Given
        val state = detailsState(accountInfo = info())

        // When
        val info = mapper.mapDetails(state).info

        // Then
        assertEquals(
            AccountInfoState(
                loginMethod = LoginMethod.GOOGLE,
                lastLoginDay = null,
                lastLoginTime = null,
                createdOn = null,
            ),
            info,
        )
    }

    @Test
    fun `GIVEN an expanded list of devices WHEN mapping the account THEN has each device in order`() {
        // Given
        val state = detailsState(devices = Loadable.Loaded(listOf(computer, phone))).copy(isDevicesExpanded = true)

        // When
        val mapped = mapper.mapDetails(state)

        // Then
        assertEquals(
            emptyDetails.copy(
                isLoading = true,
                devices = listOf(
                    DeviceState(
                        id = "1",
                        name = "PC",
                        formFactor = DeviceFormFactor.COMPUTER,
                        isCurrent = true,
                        location = "Recife, Brazil",
                        lastActive = RelativeTimeState(
                            kind = RelativeTimeKind.Now,
                            count = null,
                            date = null,
                        ),
                        isSigningOut = false,
                    ),
                    DeviceState(
                        id = "2",
                        name = "Phone",
                        formFactor = DeviceFormFactor.PHONE,
                        isCurrent = false,
                        location = null,
                        lastActive = RelativeTimeState(
                            kind = RelativeTimeKind.HoursAgo,
                            count = 5,
                            date = null,
                        ),
                        isSigningOut = true,
                    ),
                ),
                isDevicesExpanded = true,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN no devices WHEN mapping the account THEN the list is empty and not loading`() {
        // Given
        val state = detailsState(devices = Loadable.Loaded(emptyList()))

        // When
        val devices = mapper.mapDetails(state).devices

        // Then
        assertEquals(emptyList(), devices)
    }

    @Test
    fun `GIVEN every event of the account WHEN mapping them THEN each becomes the matching one`() {
        // Given
        val state = detailsState(devices = Loadable.Loaded(listOf(computer, phone)))
        val events = listOf(
            AccountDetailsEvent.ToggleDevices,
            AccountDetailsEvent.RenameDevice(id = "1"),
            AccountDetailsEvent.SignOutDevice(id = "2"),
            AccountDetailsEvent.Logout,
            AccountDetailsEvent.Close,
        )

        // When
        val mapped = events.map { event ->
            mapper.mapDetailsEventOrNull(
                event = event,
                state = state,
            )
        }

        // Then
        assertEquals(
            listOf<AccountDetailsUiEvent?>(
                AccountDetailsUiEvent.OnToggleDevices,
                AccountDetailsUiEvent.OnRenameDeviceClick(computer),
                AccountDetailsUiEvent.OnSignOutDeviceClick(phone),
                AccountDetailsUiEvent.OnLogoutClick,
                AccountDetailsUiEvent.OnClose,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a device out of the list or a list that loads WHEN mapping its events THEN there is none`() {
        // Given
        val states = listOf(
            detailsState(devices = Loadable.Loaded(listOf(computer))),
            detailsState(),
        )
        val events = listOf(
            AccountDetailsEvent.RenameDevice(id = "2"),
            AccountDetailsEvent.SignOutDevice(id = "2"),
        )

        // When
        val mapped = states.flatMap { state ->
            events.mapNotNull { event ->
                mapper.mapDetailsEventOrNull(
                    event = event,
                    state = state,
                )
            }
        }

        // Then
        assertEquals(emptyList(), mapped)
    }

    @Test
    fun `GIVEN every message of the account WHEN mapping its action THEN crosses with that message`() {
        // Given
        val actions = AccountDetailsMessage.entries.map(AccountDetailsUiAction::ShowSnackbar)

        // When
        val mapped = actions.map(mapper::mapDetailsAction)

        // Then
        assertEquals(
            listOf<AccountDetailsAction>(
                AccountDetailsAction.Notify(AccountDetailsMessage.DEVICE_SIGNED_OUT),
                AccountDetailsAction.Notify(AccountDetailsMessage.ACTION_ERROR),
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN the name of a device WHEN mapping its renaming THEN starts from that name`() {
        // Given
        val name = "PC"

        // When
        val mapped = mapper.mapRename(name)

        // Then
        assertEquals(RenameDeviceState(name = "PC"), mapped)
    }

    @Test
    fun `GIVEN the events of the renaming WHEN mapping them THEN confirms the new name or dismisses`() {
        // Given
        val events = listOf(RenameDeviceEvent.Save("My PC"), RenameDeviceEvent.Cancel)

        // When
        val mapped = events.map(mapper::mapRenameEvent)

        // Then
        assertEquals(
            listOf<RenameDeviceUiEvent>(RenameDeviceUiEvent.OnConfirmClick("My PC"), RenameDeviceUiEvent.OnDismiss),
            mapped,
        )
    }

    @Test
    fun `GIVEN a renaming that failed WHEN mapping its action THEN is an error`() {
        // Given
        val action = RenameDeviceUiAction.ShowError

        // When
        val mapped = mapper.mapRenameAction(action)

        // Then
        assertEquals<ErrorAction>(ErrorAction.Failed, mapped)
    }

    @Test
    fun `GIVEN every step of the deletion WHEN mapping it THEN has its status`() {
        // Given
        val states = listOf(
            DeleteAccountUiStatus.Idle,
            DeleteAccountUiStatus.Deleting(DeleteAccountPhase.DELETING_DATA),
            DeleteAccountUiStatus.Deleting(DeleteAccountPhase.CLOSING_ACCOUNT),
            DeleteAccountUiStatus.Deleted,
        ).map { status -> deletionState(status = status) }

        // When
        val statuses = states.map { state -> mapper.mapDeletion(state).status }

        // Then
        assertEquals(
            listOf(
                DeleteAccountStatus.Asking,
                DeleteAccountStatus.DeletingData,
                DeleteAccountStatus.ClosingAccount,
                DeleteAccountStatus.Deleted,
            ),
            statuses,
        )
    }

    @Test
    fun `GIVEN a free account whose keyword loads WHEN mapping the deletion THEN can not be confirmed`() {
        // Given
        val state = deletionState()

        // When
        val mapped = mapper.mapDeletion(state)

        // Then
        assertEquals(
            DeleteAccountState(
                status = DeleteAccountStatus.Asking,
                keyword = null,
                isConfirmEnabled = false,
                isPro = false,
                store = null,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a Pro account with the keyword typed WHEN mapping the deletion THEN has its store and is confirmable`() {
        // Given
        val state = deletionState().copy(
            confirmationText = "delete",
            confirmationKeyword = "DELETE",
            isConfirmEnabled = true,
            isProUser = true,
            subscriptionStore = PurchaseStore.APP_STORE,
        )

        // When
        val mapped = mapper.mapDeletion(state)

        // Then
        assertEquals(
            DeleteAccountState(
                status = DeleteAccountStatus.Asking,
                keyword = "DELETE",
                isConfirmEnabled = true,
                isPro = true,
                store = PurchaseStore.APP_STORE,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN every event of the deletion WHEN mapping them THEN each becomes the matching one`() {
        // Given
        val events = listOf(
            DeleteAccountEvent.ChangeText("DEL"),
            DeleteAccountEvent.Confirm,
            DeleteAccountEvent.Cancel,
        )

        // When
        val mapped = events.map(mapper::mapDeletionEvent)

        // Then
        assertEquals(
            listOf<DeleteAccountUiEvent>(
                DeleteAccountUiEvent.OnConfirmationTextChange("DEL"),
                DeleteAccountUiEvent.OnConfirmDelete,
                DeleteAccountUiEvent.OnCancel,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN the ends of the deletion WHEN mapping their actions THEN tells the error from the success`() {
        // Given
        val actions = listOf(DeleteAccountUiAction.ShowError, DeleteAccountUiAction.NotifySuccess)

        // When
        val mapped = actions.map(mapper::mapDeletionAction)

        // Then
        assertEquals(listOf<DeleteAccountAction>(DeleteAccountAction.Failed, DeleteAccountAction.Deleted), mapped)
    }

    private val emptyDetails: AccountDetailsState
        get() = AccountDetailsState(
            isLoading = false,
            name = null,
            email = null,
            photoUrl = null,
            info = null,
            devices = null,
            isDevicesExpanded = false,
        )

    private fun detailsState(
        profile: Loadable<UserProfile?> = Loadable.Loading,
        accountInfo: Loadable<AccountInfo?> = Loadable.Loading,
        devices: Loadable<List<DeviceUiModel>> = Loadable.Loading,
    ): AccountDetailsUiState = AccountDetailsUiState(
        profile = profile,
        accountInfo = accountInfo,
        devices = devices,
        isDevicesExpanded = false,
    )

    private fun info(
        lastSignInAt: Instant? = null,
        createdAt: Instant? = null,
    ): Loadable<AccountInfo?> = Loadable.Loaded(
        AccountInfo(
            loginMethod = LoginMethod.GOOGLE,
            lastSignInAt = lastSignInAt,
            createdAt = createdAt,
        ),
    )

    private fun profile(
        displayName: String? = "Ana",
        avatar: AvatarSource = AvatarSource.Remote("https://example.com/ana.png"),
    ): UserProfile = UserProfile(
        userId = "user-1",
        displayName = displayName,
        email = "ana@example.com",
        avatar = avatar,
        hasVisiblePhoto = true,
        hasProviderPhoto = false,
        isUsingProviderPhoto = false,
        provider = "google",
    )

    private fun deletionState(status: DeleteAccountUiStatus = DeleteAccountUiStatus.Idle): DeleteAccountUiState =
        DeleteAccountUiState(
            status = status,
            confirmationText = "",
            isConfirmEnabled = false,
            isProUser = false,
            subscriptionStore = null,
            confirmationKeyword = null,
        )
}
