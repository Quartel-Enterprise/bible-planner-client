package com.quare.bibleplanner.windows.bridge.screen.account

import com.quare.bibleplanner.core.date.systemTimeZone
import com.quare.bibleplanner.core.date.toDateRepresentation
import com.quare.bibleplanner.core.profile.domain.model.displayNameOrNull
import com.quare.bibleplanner.feature.accountdetails.presentation.model.AccountDetailsUiAction
import com.quare.bibleplanner.feature.accountdetails.presentation.model.AccountDetailsUiEvent
import com.quare.bibleplanner.feature.accountdetails.presentation.model.AccountDetailsUiState
import com.quare.bibleplanner.feature.accountdetails.presentation.model.AccountInfo
import com.quare.bibleplanner.feature.accountdetails.presentation.model.DeviceUiModel
import com.quare.bibleplanner.feature.accountdetails.presentation.model.RenameDeviceUiAction
import com.quare.bibleplanner.feature.accountdetails.presentation.model.RenameDeviceUiEvent
import com.quare.bibleplanner.feature.deleteaccount.domain.usecase.DeleteAccountPhase
import com.quare.bibleplanner.feature.deleteaccount.presentation.model.DeleteAccountUiAction
import com.quare.bibleplanner.feature.deleteaccount.presentation.model.DeleteAccountUiEvent
import com.quare.bibleplanner.feature.deleteaccount.presentation.model.DeleteAccountUiState
import com.quare.bibleplanner.feature.deleteaccount.presentation.model.DeleteAccountUiStatus
import com.quare.bibleplanner.windows.bridge.screen.dialog.ErrorAction
import com.quare.bibleplanner.windows.bridge.screen.profile.toPhotoUrl
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import software.quare.loadable.Loadable
import software.quare.loadable.valueOrNull

// Why: the zone is read each time, as the day relative to today is, so both follow one that changes while the app runs.
internal class AccountMapper(
    private val getTimeZone: () -> TimeZone = { systemTimeZone },
) {
    fun mapDetails(state: AccountDetailsUiState): AccountDetailsState {
        val profile = state.profile.valueOrNull()
        val accountInfo = state.accountInfo.valueOrNull()
        val isStillLoading = state.profile is Loadable.Loading || state.accountInfo is Loadable.Loading
        return AccountDetailsState(
            isLoading = profile == null && accountInfo == null && isStillLoading,
            name = profile?.displayNameOrNull,
            email = profile?.email,
            photoUrl = profile?.avatar?.toPhotoUrl(),
            info = accountInfo?.let(::mapInfo),
            devices = state.devices.valueOrNull()?.map(::mapDevice),
            isDevicesExpanded = state.isDevicesExpanded,
        )
    }

    // Why: null for a device that left the list meanwhile.
    fun mapDetailsEventOrNull(
        event: AccountDetailsEvent,
        state: AccountDetailsUiState,
    ): AccountDetailsUiEvent? = when (event) {
        AccountDetailsEvent.ToggleDevices -> AccountDetailsUiEvent.OnToggleDevices

        is AccountDetailsEvent.RenameDevice ->
            state.findDevice(event.id)?.let(AccountDetailsUiEvent::OnRenameDeviceClick)

        is AccountDetailsEvent.SignOutDevice ->
            state.findDevice(event.id)?.let(AccountDetailsUiEvent::OnSignOutDeviceClick)

        AccountDetailsEvent.Logout -> AccountDetailsUiEvent.OnLogoutClick

        AccountDetailsEvent.Close -> AccountDetailsUiEvent.OnClose
    }

    fun mapDetailsAction(action: AccountDetailsUiAction): AccountDetailsAction = when (action) {
        is AccountDetailsUiAction.ShowSnackbar -> AccountDetailsAction.Notify(action.message)
    }

    fun mapRename(currentName: String): RenameDeviceState = RenameDeviceState(name = currentName)

    fun mapRenameEvent(event: RenameDeviceEvent): RenameDeviceUiEvent = when (event) {
        is RenameDeviceEvent.Save -> RenameDeviceUiEvent.OnConfirmClick(event.name)
        RenameDeviceEvent.Cancel -> RenameDeviceUiEvent.OnDismiss
    }

    fun mapRenameAction(action: RenameDeviceUiAction): ErrorAction = when (action) {
        RenameDeviceUiAction.ShowError -> ErrorAction.Failed
    }

    fun mapDeletion(state: DeleteAccountUiState): DeleteAccountState = DeleteAccountState(
        status = when (val status = state.status) {
            DeleteAccountUiStatus.Idle -> DeleteAccountStatus.Asking

            is DeleteAccountUiStatus.Deleting -> when (status.phase) {
                DeleteAccountPhase.DELETING_DATA -> DeleteAccountStatus.DeletingData
                DeleteAccountPhase.CLOSING_ACCOUNT -> DeleteAccountStatus.ClosingAccount
            }

            DeleteAccountUiStatus.Deleted -> DeleteAccountStatus.Deleted
        },
        keyword = state.confirmationKeyword,
        isConfirmEnabled = state.isConfirmEnabled,
        isPro = state.isProUser,
        store = state.subscriptionStore,
    )

    fun mapDeletionEvent(event: DeleteAccountEvent): DeleteAccountUiEvent = when (event) {
        is DeleteAccountEvent.ChangeText -> DeleteAccountUiEvent.OnConfirmationTextChange(event.text)
        DeleteAccountEvent.Confirm -> DeleteAccountUiEvent.OnConfirmDelete
        DeleteAccountEvent.Cancel -> DeleteAccountUiEvent.OnCancel
    }

    fun mapDeletionAction(action: DeleteAccountUiAction): DeleteAccountAction = when (action) {
        DeleteAccountUiAction.ShowError -> DeleteAccountAction.Failed
        DeleteAccountUiAction.NotifySuccess -> DeleteAccountAction.Deleted
    }

    private fun mapInfo(info: AccountInfo): AccountInfoState {
        val timeZone = getTimeZone()
        val lastLogin = info.lastSignInAt?.toLocalDateTime(timeZone)
        return AccountInfoState(
            loginMethod = info.loginMethod,
            lastLoginDay = lastLogin?.date?.toDateRepresentation()?.toState(),
            // Why: the app shows no seconds, and a time without them always crosses in the same form.
            lastLoginTime = lastLogin?.let { dateTime ->
                LocalTime(
                    hour = dateTime.hour,
                    minute = dateTime.minute,
                )
            },
            createdOn = info.createdAt?.toLocalDateTime(timeZone)?.date,
        )
    }

    private fun mapDevice(device: DeviceUiModel): DeviceState = DeviceState(
        id = device.id,
        name = device.name,
        formFactor = device.formFactor,
        isCurrent = device.isCurrentDevice,
        location = device.locationLine,
        lastActive = device.lastActive.toState(),
        isSigningOut = device.isSigningOut,
    )

    private fun AccountDetailsUiState.findDevice(id: String): DeviceUiModel? =
        devices.valueOrNull()?.find { device -> device.id == id }
}
