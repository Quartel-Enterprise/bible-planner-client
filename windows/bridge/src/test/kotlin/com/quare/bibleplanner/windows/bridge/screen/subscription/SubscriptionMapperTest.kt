package com.quare.bibleplanner.windows.bridge.screen.subscription

import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.PendingPlanChangeUiModel
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.PlanChangeMessage
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.PlanSwitchTiming
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.PlanSwitchUiModel
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.ProPerk
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsDialog
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiAction
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiEvent
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiState
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionManagement
import com.quare.bibleplanner.windows.bridge.screen.help.LinkAction
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

internal class SubscriptionMapperTest {
    private val mapper = SubscriptionMapper()
    private val perks = listOf(ProPerk.DAY_STUDY, ProPerk.CHAT)
    private val webSubscription = SubscriptionDetailsUiState.Loaded(
        planType = ProPlanType.MONTHLY,
        purchaseDate = LocalDateTime.parse("2026-12-01T23:59:00"),
        expirationDate = LocalDateTime.parse("2027-01-01T00:00:00"),
        isEndless = false,
        willRenew = true,
        store = PurchaseStore.WEB,
        management = SubscriptionManagement.PORTAL,
        hasManagePage = true,
        planSwitch = PlanSwitchUiModel(
            targetPlan = ProPlanType.ANNUAL,
            targetPriceText = "$29.99",
            savingsPercent = 37,
            timing = PlanSwitchTiming.IN_PORTAL,
        ),
        pendingChange = null,
        failedPayment = null,
        isOffline = false,
        isBusy = false,
        dialog = null,
        perks = perks,
    )

    @Test
    fun `GIVEN a subscription that loads and none WHEN mapping THEN has only its content and perks`() {
        // Given
        val uiStates = listOf(
            SubscriptionDetailsUiState.Loading,
            SubscriptionDetailsUiState.Free(
                perks = perks,
                failedPayment = null,
            ),
        )

        // When
        val states = uiStates.map(mapper::mapState)

        // Then
        assertEquals(
            listOf(
                SubscriptionState(
                    content = SubscriptionContent.Loading,
                    loaded = null,
                    perks = emptyList(),
                ),
                SubscriptionState(
                    content = SubscriptionContent.Free,
                    loaded = null,
                    perks = perks,
                ),
            ),
            states,
        )
    }

    @Test
    fun `GIVEN a subscription of the website WHEN mapping the state THEN has each value and its days only`() {
        // Given
        val uiState = webSubscription

        // When
        val state = mapper.mapState(uiState)

        // Then
        assertEquals(
            SubscriptionState(
                content = SubscriptionContent.Loaded,
                loaded = LoadedSubscriptionState(
                    plan = ProPlanType.MONTHLY,
                    purchaseDate = LocalDate.parse("2026-12-01"),
                    expirationDate = LocalDate.parse("2027-01-01"),
                    isEndless = false,
                    willRenew = true,
                    store = PurchaseStore.WEB,
                    management = SubscriptionManagement.PORTAL,
                    hasManagePage = true,
                    planSwitch = PlanSwitchState(
                        target = ProPlanType.ANNUAL,
                        price = "$29.99",
                        savingsPercent = 37,
                    ),
                    isOffline = false,
                    dialog = null,
                ),
                perks = perks,
            ),
            state,
        )
    }

    @Test
    fun `GIVEN a Pro that was granted seen offline WHEN mapping the state THEN has no dates or store or switch`() {
        // Given
        val uiState = webSubscription.copy(
            planType = ProPlanType.UNKNOWN,
            purchaseDate = null,
            expirationDate = null,
            isEndless = true,
            willRenew = false,
            store = null,
            management = SubscriptionManagement.GRANTED,
            hasManagePage = false,
            planSwitch = null,
            isOffline = true,
        )

        // When
        val loaded = mapper.mapState(uiState).loaded

        // Then
        assertEquals(
            LoadedSubscriptionState(
                plan = ProPlanType.UNKNOWN,
                purchaseDate = null,
                expirationDate = null,
                isEndless = true,
                willRenew = false,
                store = null,
                management = SubscriptionManagement.GRANTED,
                hasManagePage = false,
                planSwitch = null,
                isOffline = true,
                dialog = null,
            ),
            loaded,
        )
    }

    @Test
    fun `GIVEN a switch with no price and no saving WHEN mapping the state THEN keeps only its plan`() {
        // Given
        val uiState = webSubscription.copy(
            planType = ProPlanType.ANNUAL,
            planSwitch = PlanSwitchUiModel(
                targetPlan = ProPlanType.MONTHLY,
                targetPriceText = null,
                savingsPercent = null,
                timing = PlanSwitchTiming.IN_PORTAL,
            ),
        )

        // When
        val planSwitch = mapper.mapState(uiState).loaded?.planSwitch

        // Then
        assertEquals(
            PlanSwitchState(
                target = ProPlanType.MONTHLY,
                price = null,
                savingsPercent = null,
            ),
            planSwitch,
        )
    }

    @Test
    fun `GIVEN each confirmation and none WHEN mapping the state THEN has the one that is open`() {
        // Given
        val dialogs = SubscriptionDetailsDialog.entries + null

        // When
        val mapped = dialogs.map { dialog -> mapper.mapState(webSubscription.copy(dialog = dialog)).loaded?.dialog }

        // Then
        assertEquals(dialogs, mapped)
    }

    @Test
    fun `GIVEN a plan change that waits and one on its way WHEN mapping the state THEN neither crosses`() {
        // Given
        val uiStates = listOf(
            webSubscription.copy(
                pendingChange = PendingPlanChangeUiModel(
                    targetPlan = ProPlanType.ANNUAL,
                    effectiveDate = LocalDateTime.parse("2027-01-01T00:00:00"),
                ),
            ),
            webSubscription.copy(isBusy = true),
        )

        // When
        val states = uiStates.map(mapper::mapState)

        // Then
        assertEquals(List(uiStates.size) { mapper.mapState(webSubscription) }, states)
    }

    @Test
    fun `GIVEN every event WHEN mapping them THEN each becomes the one of the shared ViewModel`() {
        // Given
        val events = listOf(
            SubscriptionEvent.Manage,
            SubscriptionEvent.SwitchPlan,
            SubscriptionEvent.ConfirmSwitch,
            SubscriptionEvent.CancelSubscription,
            SubscriptionEvent.ConfirmCancel,
            SubscriptionEvent.KeepPro,
            SubscriptionEvent.DismissDialog,
            SubscriptionEvent.SeePro,
            SubscriptionEvent.Back,
        )

        // When
        val uiEvents = events.map { event ->
            mapper.mapEvent(
                event = event,
                state = webSubscription,
            )
        }

        // Then
        assertEquals(
            listOf(
                SubscriptionDetailsUiEvent.OnManageSubscriptionClick,
                SubscriptionDetailsUiEvent.OnSwitchPlanClick,
                SubscriptionDetailsUiEvent.OnConfirmPlanSwitch,
                SubscriptionDetailsUiEvent.OnCancelSubscriptionClick,
                SubscriptionDetailsUiEvent.OnConfirmCancel,
                SubscriptionDetailsUiEvent.OnKeepProClick,
                SubscriptionDetailsUiEvent.OnDialogDismiss,
                SubscriptionDetailsUiEvent.OnSeeProClick,
                SubscriptionDetailsUiEvent.Dismiss,
            ),
            uiEvents,
        )
    }

    @Test
    fun `GIVEN a subscription that went offline WHEN answering its questions THEN closes them`() {
        // Given
        val offline = webSubscription.copy(isOffline = true)
        val events = listOf(SubscriptionEvent.ConfirmSwitch, SubscriptionEvent.ConfirmCancel, SubscriptionEvent.KeepPro)

        // When
        val uiEvents = events.map { event ->
            mapper.mapEvent(
                event = event,
                state = offline,
            )
        }

        // Then
        assertEquals(
            listOf(
                SubscriptionDetailsUiEvent.OnDialogDismiss,
                SubscriptionDetailsUiEvent.OnDialogDismiss,
                SubscriptionDetailsUiEvent.OnKeepProClick,
            ),
            uiEvents,
        )
    }

    @Test
    fun `GIVEN a link WHEN mapping the action THEN crosses with its address`() {
        // Given
        val action = SubscriptionDetailsUiAction.OpenLink("https://example.com/portal")

        // When
        val mapped = mapper.mapActionOrNull(action)

        // Then
        assertEquals(LinkAction.OpenLink("https://example.com/portal"), mapped)
    }

    @Test
    fun `GIVEN the actions of the stores WHEN mapping them THEN give nothing`() {
        // Given
        val actions = listOf(SubscriptionDetailsUiAction.OpenAppleSubscriptions) +
            PlanChangeMessage.entries.map { message ->
                SubscriptionDetailsUiAction.ShowPlanChangeMessage(
                    message = message,
                    plan = ProPlanType.ANNUAL,
                    date = null,
                )
            }

        // When
        val mapped = actions.mapNotNull(mapper::mapActionOrNull)

        // Then
        assertEquals(emptyList(), mapped)
    }
}
