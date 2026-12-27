package com.quare.bibleplanner.windows.bridge.screen.donation

import com.quare.bibleplanner.feature.donation.pixqr.presentation.PixQrUiEvent
import com.quare.bibleplanner.feature.donation.presentation.DonationSection
import com.quare.bibleplanner.feature.donation.presentation.DonationType
import com.quare.bibleplanner.feature.donation.presentation.DonationUiAction
import com.quare.bibleplanner.feature.donation.presentation.DonationUiEvent
import com.quare.bibleplanner.feature.donation.presentation.DonationUiState
import com.quare.bibleplanner.feature.donation.presentation.address
import com.quare.bibleplanner.windows.bridge.screen.dialog.ConfirmationEvent
import kotlinx.coroutines.test.runTest
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal class DonationMapperTest {
    private val mapper = DonationMapper()

    @Test
    fun `GIVEN the sections in an order WHEN mapping the state THEN keeps it`() {
        // Given
        val order = listOf(
            DonationSection.PIX,
            DonationSection.GITHUB,
            DonationSection.USDT,
            DonationSection.BITCOIN,
        )

        // When
        val state = mapper.mapState(state(sections = order))

        // Then
        assertEquals(order, state.sections.map(DonationSectionState::kind))
    }

    @Test
    fun `GIVEN each section WHEN mapping the state THEN lists its own addresses`() {
        // Given
        val uiState = state()

        // When
        val sections = mapper.mapState(uiState).sections

        // Then
        assertEquals(
            mapOf(
                DonationSection.BITCOIN to listOf(DonationType.BTC_ONCHAIN, DonationType.BTC_LIGHTNING),
                DonationSection.USDT to listOf(DonationType.USDT_ERC20, DonationType.USDT_TRC20),
                DonationSection.PIX to listOf(DonationType.PIX),
                DonationSection.GITHUB to emptyList(),
            ),
            sections.associate { section -> section.kind to section.addresses.map(DonationAddressState::type) },
        )
    }

    // Why: assertTrue and not assertEquals, whose message would write the real addresses to the log.
    @Test
    fun `GIVEN every section WHEN mapping the state THEN each address is the one of its type`() {
        // Given
        val uiState = state()

        // When
        val addresses = mapper.mapState(uiState).sections.flatMap(DonationSectionState::addresses)

        // Then
        assertTrue(addresses.all { address -> address.address == address.type.address })
    }

    @Test
    fun `GIVEN one section expanded at a time WHEN mapping the state THEN only that one is expanded`() {
        // Given
        val uiStates = listOf(
            state(isBitcoinExpanded = true),
            state(isUsdtExpanded = true),
            state(isPixExpanded = true),
            state(),
        )

        // When
        val expanded = uiStates.map(::expandedSections)

        // Then
        assertEquals(
            listOf(
                listOf(DonationSection.BITCOIN),
                listOf(DonationSection.USDT),
                listOf(DonationSection.PIX),
                emptyList(),
            ),
            expanded,
        )
    }

    @Test
    fun `GIVEN every other section expanded WHEN mapping the state THEN GitHub is not`() {
        // Given
        val uiState = state(
            isBitcoinExpanded = true,
            isUsdtExpanded = true,
            isPixExpanded = true,
        )

        // When
        val expanded = expandedSections(uiState)

        // Then
        assertEquals(listOf(DonationSection.BITCOIN, DonationSection.USDT, DonationSection.PIX), expanded)
    }

    @Test
    fun `GIVEN an address copied and none WHEN mapping the state THEN has the one copied last`() {
        // Given
        val copiedTypes = listOf(DonationType.USDT_TRC20, null)

        // When
        val copied = copiedTypes.map { type -> mapper.mapState(state(copiedType = type)).copied }

        // Then
        assertEquals(copiedTypes, copied)
    }

    @Test
    fun `GIVEN sections collapsed and expanded WHEN asking for each THEN toggles only the ones that are not so`() {
        // Given
        val sections = DonationSection.entries
        val toggles = listOf(DonationUiEvent.ToggleBitcoin, DonationUiEvent.ToggleUsdt, DonationUiEvent.TogglePix, null)

        // When
        val mapped = listOf(true, false).associateWith { isExpanded ->
            listOf(true, false).associateWith { wanted ->
                sections.map { section ->
                    mapOrNull(
                        event = DonationEvent.SetExpanded(
                            section = section,
                            isExpanded = wanted,
                        ),
                        isExpanded = isExpanded,
                    )
                }
            }
        }

        // Then
        assertEquals(listOf(toggles, toggles), listOf(mapped[true]?.get(false), mapped[false]?.get(true)))
        assertEquals(
            List(2) { List(sections.size) { null } },
            listOf(mapped[true]?.get(true), mapped[false]?.get(false)),
        )
    }

    @Test
    fun `GIVEN every address WHEN mapping its copy THEN copies that one`() {
        // Given
        val types = DonationType.entries

        // When
        val uiEvents = types.map { type -> mapOrNull(DonationEvent.Copy(type)) }

        // Then
        assertEquals(types.map<DonationType, DonationUiEvent?>(DonationUiEvent::Copy), uiEvents)
    }

    @Test
    fun `GIVEN the QR code and the close WHEN mapping their events THEN each becomes its own`() {
        // Given
        val events = listOf(DonationEvent.OpenPixQr, DonationEvent.OpenSponsors, DonationEvent.Close)

        // When
        val uiEvents = events.map(::mapOrNull)

        // Then
        assertEquals(
            listOf<DonationUiEvent?>(
                DonationUiEvent.OpenPixQr,
                DonationUiEvent.OpenGitHubSponsors,
                DonationUiEvent.Dismiss,
            ),
            uiEvents,
        )
    }

    private fun mapOrNull(
        event: DonationEvent,
        isExpanded: Boolean = false,
    ): DonationUiEvent? = mapper.mapEventOrNull(
        event = event,
        state = DonationUiState(
            isBitcoinExpanded = isExpanded,
            isUsdtExpanded = isExpanded,
            isPixExpanded = isExpanded,
            copiedType = null,
            sections = DonationSection.entries,
        ),
    )

    @Test
    fun `GIVEN a copy and a link WHEN mapping the actions THEN each keeps its value`() {
        // Given
        val uiActions = listOf(
            DonationUiAction.Copy("a-key"),
            DonationUiAction.OpenUrl("https://example.com"),
        )

        // When
        val actions = uiActions.map(mapper::mapAction)

        // Then
        assertEquals(
            listOf(
                DonationAction.Copy("a-key"),
                DonationAction.OpenLink("https://example.com"),
            ),
            actions,
        )
    }

    // Why: these bytes give the characters and the padding that tell standard base64 from the one for addresses.
    @Test
    fun `GIVEN a picture WHEN mapping the QR code THEN has its bytes in standard base64`() = runTest {
        // Given
        val picture = byteArrayOf(-5, -1)

        // When
        val state = mapper.mapPixQr { picture }

        // Then
        assertEquals(PixQrState(picture = "+/8="), state)
    }

    @Test
    fun `GIVEN a picture that can not be read WHEN mapping the QR code THEN there is none`() = runTest {
        // Given
        val loadPicture: suspend () -> ByteArray = { throw IOException("missing") }

        // When
        val state = mapper.mapPixQr(loadPicture)

        // Then
        assertEquals(PixQrState(picture = null), state)
    }

    @Test
    fun `GIVEN a load that is canceled WHEN mapping the QR code THEN the cancellation goes on`() = runTest {
        // Given
        val loadPicture: suspend () -> ByteArray = { throw CancellationException("closed") }

        // When
        val result = runCatching { mapper.mapPixQr(loadPicture) }

        // Then
        assertIs<CancellationException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN every answer of the QR code WHEN mapping it THEN closes the dialog`() {
        // Given
        val events = listOf(ConfirmationEvent.Confirm, ConfirmationEvent.Cancel)

        // When
        val uiEvents = events.map(mapper::mapPixQrEvent)

        // Then
        assertEquals(listOf<PixQrUiEvent>(PixQrUiEvent.Dismiss, PixQrUiEvent.Dismiss), uiEvents)
    }

    private fun expandedSections(state: DonationUiState): List<DonationSection> = mapper
        .mapState(state)
        .sections
        .filter(DonationSectionState::isExpanded)
        .map(DonationSectionState::kind)

    private fun state(
        isBitcoinExpanded: Boolean = false,
        isUsdtExpanded: Boolean = false,
        isPixExpanded: Boolean = false,
        copiedType: DonationType? = null,
        sections: List<DonationSection> = DonationSection.entries,
    ): DonationUiState = DonationUiState(
        isBitcoinExpanded = isBitcoinExpanded,
        isUsdtExpanded = isUsdtExpanded,
        isPixExpanded = isPixExpanded,
        copiedType = copiedType,
        sections = sections,
    )
}
