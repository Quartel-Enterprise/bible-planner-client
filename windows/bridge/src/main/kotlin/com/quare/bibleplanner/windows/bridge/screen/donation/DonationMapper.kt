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
                isExpanded = when (section) {
                    DonationSection.BITCOIN -> state.isBitcoinExpanded
                    DonationSection.USDT -> state.isUsdtExpanded
                    DonationSection.PIX -> state.isPixExpanded
                    DonationSection.GITHUB -> false
                },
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

    fun mapEvent(event: DonationEvent): DonationUiEvent = when (event) {
        is DonationEvent.Toggle -> when (event.section) {
            DonationSection.BITCOIN -> DonationUiEvent.ToggleBitcoin
            DonationSection.USDT -> DonationUiEvent.ToggleUsdt
            DonationSection.PIX -> DonationUiEvent.TogglePix
            DonationSection.GITHUB -> DonationUiEvent.OpenGitHubSponsors
        }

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

    private fun DonationSection.toTypes(): List<DonationType> = when (this) {
        DonationSection.BITCOIN -> listOf(DonationType.BTC_ONCHAIN, DonationType.BTC_LIGHTNING)
        DonationSection.USDT -> listOf(DonationType.USDT_ERC20, DonationType.USDT_TRC20)
        DonationSection.PIX -> listOf(DonationType.PIX)
        DonationSection.GITHUB -> emptyList()
    }
}
