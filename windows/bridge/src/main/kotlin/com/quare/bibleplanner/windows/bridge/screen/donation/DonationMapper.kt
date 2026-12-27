package com.quare.bibleplanner.windows.bridge.screen.donation

import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.feature.donation.pixqr.presentation.PixQrUiEvent
import com.quare.bibleplanner.feature.donation.presentation.DonationSection
import com.quare.bibleplanner.feature.donation.presentation.DonationType
import com.quare.bibleplanner.feature.donation.presentation.DonationUiAction
import com.quare.bibleplanner.feature.donation.presentation.DonationUiEvent
import com.quare.bibleplanner.feature.donation.presentation.DonationUiState
import com.quare.bibleplanner.feature.donation.presentation.address
import com.quare.bibleplanner.windows.bridge.screen.dialog.ConfirmationEvent
import kotlin.io.encoding.Base64

internal class DonationMapper {
    fun mapState(state: DonationUiState): DonationState = DonationState(
        sections = state.sections.map { section ->
            DonationSectionState(
                kind = section,
                isExpanded = state.isExpanded(section),
                addresses = section.toTypes().map { type ->
                    DonationAddressState(
                        type = type,
                        address = type.address,
                    )
                },
            )
        },
        copied = state.copiedType,
    )

    // Why: null for a section that is already as it is asked to be, which the shared toggle would turn around.
    fun mapEventOrNull(
        event: DonationEvent,
        state: DonationUiState,
    ): DonationUiEvent? = when (event) {
        is DonationEvent.SetExpanded -> event.section.toToggleOrNull().takeIf {
            state.isExpanded(event.section) != event.isExpanded
        }

        DonationEvent.OpenSponsors -> DonationUiEvent.OpenGitHubSponsors

        is DonationEvent.Copy -> DonationUiEvent.Copy(event.address)

        DonationEvent.OpenPixQr -> DonationUiEvent.OpenPixQr

        DonationEvent.Close -> DonationUiEvent.Dismiss
    }

    fun mapAction(action: DonationUiAction): DonationAction = when (action) {
        is DonationUiAction.Copy -> DonationAction.Copy(action.text)
        is DonationUiAction.OpenUrl -> DonationAction.OpenLink(action.url)
    }

    suspend fun mapPixQr(loadPicture: suspend () -> ByteArray): PixQrState = PixQrState(
        picture = suspendRunCatching { loadPicture() }.getOrNull()?.let(Base64::encode),
    )

    // Why: the dialog only closes, whatever the answer.
    fun mapPixQrEvent(event: ConfirmationEvent): PixQrUiEvent = when (event) {
        ConfirmationEvent.Confirm, ConfirmationEvent.Cancel -> PixQrUiEvent.Dismiss
    }

    private fun DonationUiState.isExpanded(section: DonationSection): Boolean = when (section) {
        DonationSection.BITCOIN -> isBitcoinExpanded
        DonationSection.USDT -> isUsdtExpanded
        DonationSection.PIX -> isPixExpanded
        DonationSection.GITHUB -> false
    }

    private fun DonationSection.toToggleOrNull(): DonationUiEvent? = when (this) {
        DonationSection.BITCOIN -> DonationUiEvent.ToggleBitcoin
        DonationSection.USDT -> DonationUiEvent.ToggleUsdt
        DonationSection.PIX -> DonationUiEvent.TogglePix
        DonationSection.GITHUB -> null
    }

    private fun DonationSection.toTypes(): List<DonationType> = when (this) {
        DonationSection.BITCOIN -> listOf(DonationType.BTC_ONCHAIN, DonationType.BTC_LIGHTNING)
        DonationSection.USDT -> listOf(DonationType.USDT_ERC20, DonationType.USDT_TRC20)
        DonationSection.PIX -> listOf(DonationType.PIX)
        DonationSection.GITHUB -> emptyList()
    }
}
