package com.quare.bibleplanner.windows.bridge.screen.paywall

import com.quare.bibleplanner.feature.paywall.presentation.model.FixedPremiumFeature
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallUiAction
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallUiEvent
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallUiState
import com.quare.bibleplanner.feature.paywall.presentation.model.PremiumFeature
import com.quare.bibleplanner.feature.paywall.presentation.model.UnlimitedNotesPremiumFeature

internal class PaywallMapper {
    fun mapState(state: PaywallUiState): PaywallState {
        val loaded = state as? PaywallUiState.Success
        val features = loaded?.premiumFeatures.orEmpty()
        return PaywallState(
            content = when (state) {
                PaywallUiState.Loading -> PaywallContent.Loading
                PaywallUiState.Error -> PaywallContent.Failed
                is PaywallUiState.Success -> PaywallContent.Loaded
            },
            plans = loaded?.subscriptionPlans.orEmpty().map { plan ->
                PaywallPlanState(
                    type = plan.type,
                    price = plan.priceDescription,
                    savePercentage = plan.savePercentage,
                    isSelected = plan.isSelected,
                )
            },
            features = features.map(::mapFeature),
            maxFreeNotes = features.filterIsInstance<UnlimitedNotesPremiumFeature>().firstOrNull()?.maxFreeNotes,
            operation = loaded?.billingOperation,
            storeName = loaded?.storeName.orEmpty(),
        )
    }

    fun mapEvent(event: PaywallEvent): PaywallUiEvent = when (event) {
        is PaywallEvent.SelectPlan -> PaywallUiEvent.OnPlanSelected(event.plan)
        PaywallEvent.Subscribe -> PaywallUiEvent.OnStartProJourneyClick
        PaywallEvent.ReopenCheckout -> PaywallUiEvent.OnReopenCheckoutClick
        PaywallEvent.Restore -> PaywallUiEvent.OnRestorePurchases
        PaywallEvent.Retry -> PaywallUiEvent.OnRetryClick
        is PaywallEvent.OpenLegal -> PaywallUiEvent.OnLegalLinkClick(event.link)
        PaywallEvent.Back -> PaywallUiEvent.OnBackClick
    }

    fun mapAction(action: PaywallUiAction): PaywallAction = when (action) {
        is PaywallUiAction.OpenLink -> PaywallAction.OpenLink(action.url)

        is PaywallUiAction.ShowError -> PaywallAction.ShowError(
            error = action.error,
            storeName = action.storeName,
        )
    }

    private fun mapFeature(feature: PremiumFeature): PaywallFeatureKind = when (feature) {
        FixedPremiumFeature.AI_DAY_STUDY -> PaywallFeatureKind.DayStudy
        FixedPremiumFeature.AI_CHAPTER_STUDY -> PaywallFeatureKind.ChapterStudy
        FixedPremiumFeature.AI_CHAT -> PaywallFeatureKind.Chat
        FixedPremiumFeature.CHAPTER_LISTENING -> PaywallFeatureKind.ChapterListening
        FixedPremiumFeature.EPISODES -> PaywallFeatureKind.Episodes
        FixedPremiumFeature.AD_FREE -> PaywallFeatureKind.AdFree
        FixedPremiumFeature.HIGHLIGHT_COLORS -> PaywallFeatureKind.HighlightColors
        FixedPremiumFeature.SHARE_IMAGE_STYLE -> PaywallFeatureKind.ShareImageStyle
        is UnlimitedNotesPremiumFeature -> PaywallFeatureKind.UnlimitedNotes
    }
}
