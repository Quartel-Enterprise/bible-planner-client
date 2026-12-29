package com.quare.bibleplanner.windows.bridge.screen.paywall

import com.quare.bibleplanner.feature.paywall.domain.model.SubscriptionPlanType
import com.quare.bibleplanner.feature.paywall.presentation.model.FixedPremiumFeature
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallBillingOperation
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallError
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallLegalLink
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallUiAction
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallUiEvent
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallUiState
import com.quare.bibleplanner.feature.paywall.presentation.model.PremiumFeature
import com.quare.bibleplanner.feature.paywall.presentation.model.SubscriptionPlanPresentationModel
import com.quare.bibleplanner.feature.paywall.presentation.model.UnlimitedNotesPremiumFeature
import kotlin.test.Test
import kotlin.test.assertEquals

internal class PaywallMapperTest {
    private val mapper = PaywallMapper()

    @Test
    fun `GIVEN a paywall that loads or that failed WHEN mapping the state THEN has only its content`() {
        // Given
        val uiStates = listOf(PaywallUiState.Loading, PaywallUiState.Error)

        // When
        val states = uiStates.map(mapper::mapState)

        // Then
        assertEquals(
            listOf(PaywallContent.Loading, PaywallContent.Failed).map { content ->
                PaywallState(
                    content = content,
                    plans = emptyList(),
                    features = emptyList(),
                    maxFreeNotes = null,
                    operation = null,
                    storeName = "",
                )
            },
            states,
        )
    }

    @Test
    fun `GIVEN a loaded paywall WHEN mapping the state THEN has its plans and its store`() {
        // Given
        val uiState = success(
            plans = listOf(
                SubscriptionPlanPresentationModel(
                    savePercentage = 37,
                    isSelected = false,
                    priceDescription = "$29.99",
                    type = SubscriptionPlanType.Annual,
                ),
                SubscriptionPlanPresentationModel(
                    savePercentage = null,
                    isSelected = true,
                    priceDescription = "$3.99",
                    type = SubscriptionPlanType.Monthly,
                ),
            ),
        )

        // When
        val state = mapper.mapState(uiState)

        // Then
        assertEquals(
            PaywallState(
                content = PaywallContent.Loaded,
                plans = listOf(
                    PaywallPlanState(
                        type = SubscriptionPlanType.Annual,
                        price = "$29.99",
                        savePercentage = 37,
                        isSelected = false,
                    ),
                    PaywallPlanState(
                        type = SubscriptionPlanType.Monthly,
                        price = "$3.99",
                        savePercentage = null,
                        isSelected = true,
                    ),
                ),
                features = emptyList(),
                maxFreeNotes = null,
                operation = null,
                storeName = "Stripe",
            ),
            state,
        )
    }

    @Test
    fun `GIVEN every feature WHEN mapping the state THEN each is its own in the same order`() {
        // Given
        val uiState = success(
            features = listOf(
                FixedPremiumFeature.SHARE_IMAGE_STYLE,
                UnlimitedNotesPremiumFeature(maxFreeNotes = 3),
                FixedPremiumFeature.AI_DAY_STUDY,
                FixedPremiumFeature.AI_CHAPTER_STUDY,
                FixedPremiumFeature.AI_CHAT,
                FixedPremiumFeature.CHAPTER_LISTENING,
                FixedPremiumFeature.EPISODES,
                FixedPremiumFeature.AD_FREE,
                FixedPremiumFeature.HIGHLIGHT_COLORS,
            ),
        )

        // When
        val features = mapper.mapState(uiState).features

        // Then
        assertEquals(
            listOf(
                PaywallFeatureKind.ShareImageStyle,
                PaywallFeatureKind.UnlimitedNotes,
                PaywallFeatureKind.DayStudy,
                PaywallFeatureKind.ChapterStudy,
                PaywallFeatureKind.Chat,
                PaywallFeatureKind.ChapterListening,
                PaywallFeatureKind.Episodes,
                PaywallFeatureKind.AdFree,
                PaywallFeatureKind.HighlightColors,
            ),
            features,
        )
    }

    @Test
    fun `GIVEN features with and without the unlimited notes WHEN mapping THEN only the notes give a free maximum`() {
        // Given
        val uiStates = listOf(
            listOf(FixedPremiumFeature.AD_FREE, UnlimitedNotesPremiumFeature(maxFreeNotes = 5)),
            listOf(FixedPremiumFeature.AD_FREE),
        ).map { features -> success(features = features) }

        // When
        val maximums = uiStates.map { uiState -> mapper.mapState(uiState).maxFreeNotes }

        // Then
        assertEquals(listOf(5, null), maximums)
    }

    @Test
    fun `GIVEN a purchase and a restore and neither WHEN mapping the state THEN has the operation that runs`() {
        // Given
        val operations = listOf(PaywallBillingOperation.PURCHASE, PaywallBillingOperation.RESTORE, null)

        // When
        val mapped = operations.map { operation -> mapper.mapState(success(operation = operation)).operation }

        // Then
        assertEquals(operations, mapped)
    }

    @Test
    fun `GIVEN every event WHEN mapping them THEN each becomes the one of the shared ViewModel`() {
        // Given
        val events = listOf(
            PaywallEvent.SelectPlan(SubscriptionPlanType.Monthly),
            PaywallEvent.SelectPlan(SubscriptionPlanType.Annual),
            PaywallEvent.Subscribe,
            PaywallEvent.ReopenCheckout,
            PaywallEvent.Restore,
            PaywallEvent.Retry,
            PaywallEvent.OpenLegal(PaywallLegalLink.TERMS_OF_SERVICE),
            PaywallEvent.OpenLegal(PaywallLegalLink.PRIVACY_POLICY),
            PaywallEvent.Back,
        )

        // When
        val uiEvents = events.map(mapper::mapEvent)

        // Then
        assertEquals(
            listOf(
                PaywallUiEvent.OnPlanSelected(SubscriptionPlanType.Monthly),
                PaywallUiEvent.OnPlanSelected(SubscriptionPlanType.Annual),
                PaywallUiEvent.OnStartProJourneyClick,
                PaywallUiEvent.OnReopenCheckoutClick,
                PaywallUiEvent.OnRestorePurchases,
                PaywallUiEvent.OnRetryClick,
                PaywallUiEvent.OnLegalLinkClick(PaywallLegalLink.TERMS_OF_SERVICE),
                PaywallUiEvent.OnLegalLinkClick(PaywallLegalLink.PRIVACY_POLICY),
                PaywallUiEvent.OnBackClick,
            ),
            uiEvents,
        )
    }

    @Test
    fun `GIVEN a link and an error WHEN mapping the actions THEN each keeps its values`() {
        // Given
        val uiActions = listOf(
            PaywallUiAction.OpenLink("https://example.com/terms"),
            PaywallUiAction.ShowError(
                error = PaywallError.NETWORK,
                storeName = "Stripe",
            ),
        )

        // When
        val actions = uiActions.map(mapper::mapAction)

        // Then
        assertEquals(
            listOf(
                PaywallAction.OpenLink("https://example.com/terms"),
                PaywallAction.ShowError(
                    error = PaywallError.NETWORK,
                    storeName = "Stripe",
                ),
            ),
            actions,
        )
    }

    private fun success(
        plans: List<SubscriptionPlanPresentationModel> = emptyList(),
        features: List<PremiumFeature> = emptyList(),
        operation: PaywallBillingOperation? = null,
    ): PaywallUiState = PaywallUiState.Success(
        subscriptionPlans = plans,
        billingOperation = operation,
        storeName = "Stripe",
        premiumFeatures = features,
    )
}
