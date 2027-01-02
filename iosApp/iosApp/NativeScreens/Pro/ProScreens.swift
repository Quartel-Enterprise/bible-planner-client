import Shared
import SwiftUI

/// Builds the paywall and the sheets around it, each with the model that keeps its ViewModel.
enum ProScreens {
    static func paywall(route: PaywallNavRoute) -> any NativeScreen {
        SwiftUIPaywallScreen(route: route)
    }

    static func paywallTeaser(route: PaywallTeaserNavRoute) -> any NativeSheetScreen {
        let model = NativeScreenModel<PaywallTeaserViewModel, Never, any PaywallTeaserUiEvent>(
            { try NativeViewModels.shared.createPaywallTeaser(route: route) },
            deliver: { viewModel, event in viewModel.onEvent(event: event) }
        )
        return SwiftUISheetScreen(
            rootView: PaywallTeaserView(reason: TeaserReasonKind(route.reason), onEvent: model.send),
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.send(PaywallTeaserUiEventOnDismiss.shared)
            },
            onDispose: model.clear
        )
    }

    static func congrats() -> any NativeSheetScreen {
        let model = NativeScreenModel<CongratsViewModel, Never, any CongratsUiEvent>(
            { try NativeViewModels.shared.createCongrats() },
            deliver: { viewModel, event in viewModel.onEvent(event: event) }
        )
        return SwiftUISheetScreen(
            rootView: CongratsView(onEvent: model.send),
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.send(CongratsUiEventOnDismiss.shared)
            },
            onDispose: model.clear
        )
    }

    static func studyUnlock(route: StudyUnlockNavRoute) -> any NativeSheetScreen {
        let model = NativeScreenModel<StudyUnlockViewModel, StudyUnlockUiState, any StudyUnlockUiEvent>(
            { try NativeViewModels.shared.createStudyUnlock(route: route) },
            deliver: { viewModel, event in viewModel.onEvent(event: event) }
        )
        model.followState { viewModel, onEach in viewModel.stateWatcher.observe(onEach: onEach) }
        return SwiftUISheetScreen(
            rootView: StudyUnlockView(model: model),
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                model.send(StudyUnlockUiEventOnDismiss.shared)
            },
            onDispose: model.clear
        )
    }

    /// The shared UI draws this one as a dialog, so it is a system alert here.
    static func addNotesFreeWarning(route: AddNotesFreeWarningNavRoute) -> any NativeSheetScreen {
        let model = NativeScreenModel<AddNotesFreeWarningViewModel, Never, any AddNotesFreeWarningUiEvent>(
            { try NativeViewModels.shared.createAddNotesFreeWarning(route: route) },
            deliver: { viewModel, event in viewModel.onEvent(event: event) }
        )
        let strings = ProText(localization: NativeLocalization.current())
        return SwiftUISheetScreen.alert(
            title: strings.text("add_notes_title"),
            message: strings.addNotesMessage(route),
            buttons: [
                NativeAlertButton(title: strings.text("cancel"), role: .cancel) {
                    model.send(AddNotesFreeWarningUiEventOnCancel.shared)
                },
                NativeAlertButton(title: strings.text("add_notes_see_plans"), isPreferred: true) {
                    model.send(AddNotesFreeWarningUiEventOnSubscribeToPro.shared)
                },
            ],
            onDispose: model.clear
        )
    }

    /// Told once about each renewal that couldn't be charged, over whatever screen is open.
    static func paymentFailed(route: PaymentFailedNavRoute) -> any NativeSheetScreen {
        let model = NativeScreenModel<PaymentFailedViewModel, Never, any PaymentFailedUiEvent>(
            { try NativeViewModels.shared.createPaymentFailed(route: route) },
            deliver: { viewModel, event in viewModel.onEvent(event: event) }
        )
        model.followActions { viewModel in
            viewModel.actionWatcher.observe { action in
                if let openLink = action as? PaymentFailedUiActionOpenLink, let url = URL(string: openLink.url) {
                    PlatformActions.open(url)
                }
            }
        }
        let strings = ProText(localization: NativeLocalization.current())
        return SwiftUISheetScreen.alert(
            title: strings.text("payment_failed_title"),
            message: strings.paymentFailedText(
                isProEnded: route.isProEnded,
                kotlinIsoEndDate: route.proEndDate
            ),
            buttons: [
                NativeAlertButton(title: strings.text("subscription_not_now"), role: .cancel) {
                    model.send(PaymentFailedUiEventOnDismiss.shared)
                },
                NativeAlertButton(
                    title: strings.text(
                        route.hasPaymentPage ? "payment_failed_update" : "payment_failed_see_subscription"
                    ),
                    isPreferred: true
                ) {
                    model.send(PaymentFailedUiEventOnUpdatePaymentClick.shared)
                },
            ],
            onDispose: model.clear
        )
    }

    static func subscriptionDetails() -> any NativeSheetScreen {
        let model = NativeScreenModel<
            SubscriptionDetailsViewModel,
            any SubscriptionDetailsUiState,
            any SubscriptionDetailsUiEvent
        >(
            { try NativeViewModels.shared.createSubscriptionDetails() },
            deliver: { viewModel, event in viewModel.onEvent(event: event) }
        )
        // Once only, whichever way it closes: a second event would pop the route below too.
        let routeExit = RouteExit()
        let close: (any SubscriptionDetailsUiEvent) -> Void = { event in
            routeExit.leave { model.send(event) }
        }
        let appleSubscriptions = AppleSubscriptionsRequest()
        let strings = ProText(localization: NativeLocalization.current())
        model.followState { viewModel, onEach in
            viewModel.stateWatcher.observe { state in onEach(state) }
        }
        // What the ViewModel hands over after tracking a tap: a store's or the portal's page, Apple's subscriptions
        // sheet (to cancel or reactivate the plan), and how a plan change or its undo went.
        model.followActions { viewModel in
            viewModel.actionWatcher.observe { action in
                if let openLink = action as? SubscriptionDetailsUiActionOpenLink, let url = URL(string: openLink.url) {
                    PlatformActions.open(url)
                } else if action is SubscriptionDetailsUiActionOpenAppleSubscriptions {
                    appleSubscriptions.request()
                } else if let message = action as? SubscriptionDetailsUiActionShowPlanChangeMessage {
                    // Why: the sheet covers the root's snackbar, so the message shows over it while it is open.
                    NativeMessage.show(
                        planChangeText(message, strings: strings),
                        isDismissible: true,
                        buttonTitle: strings.text("ok"),
                        besides: nil
                    )
                }
            }
        }
        return SwiftUISheetScreen(
            rootView: SubscriptionDetailsView(
                model: model,
                appleSubscriptions: appleSubscriptions,
                onClose: { close(SubscriptionDetailsUiEventDismiss.shared) }
            ),
            style: .fullHeightSheet,
            onUserDismiss: viewModelDismissal(hasViewModel: model.hasViewModel) {
                close(SubscriptionDetailsUiEventDismiss.shared)
            },
            onDispose: model.clear
        )
    }

    private static func planChangeText(
        _ action: SubscriptionDetailsUiActionShowPlanChangeMessage,
        strings: ProText
    ) -> String {
        let isAnnual = ProPlanKind(action.plan) == .annual
        switch action.message.name {
        case "CHARGED_TODAY":
            return strings.text("subscription_message_charged_today")
        case "BILLED_FROM_RENEWAL":
            return strings.format("subscription_message_billed_from_renewal", date(action, strings: strings))
        case "STARTS_AT_RENEWAL":
            return strings.format("subscription_message_starts_at_renewal", date(action, strings: strings))
        case "SWITCHED_TO_MONTHLY":
            return strings.text("subscription_message_switched_monthly")
        case "UNDONE":
            return strings.text(isAnnual ? "subscription_message_undone_annual" : "subscription_message_undone_monthly")
        default:
            return strings.text("subscription_message_failed")
        }
    }

    private static func date(_ action: SubscriptionDetailsUiActionShowPlanChangeMessage, strings: ProText) -> String {
        action.date.map { strings.dateText(kotlinIsoDateTime: $0.description) } ?? ""
    }
}
