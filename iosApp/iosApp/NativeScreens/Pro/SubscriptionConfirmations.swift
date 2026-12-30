import Shared
import SwiftUI

/// Asks before switching plans: the plan now, the new one and its price, and when the store starts it.
struct SubscriptionSwitchConfirmation: View {
    let loaded: SubscriptionDetailsUiStateLoaded
    let planSwitch: PlanSwitchUiModel
    let strings: ProText
    let send: (any SubscriptionDetailsUiEvent) -> Void

    var body: some View {
        let target = ProPlanKind(planSwitch.targetPlan)
        let timing = PlanSwitchTimingKind(planSwitch.timing)
        let renewal = loaded.expirationDate.map { strings.dateText(kotlinIsoDateTime: $0.description) } ?? ""
        ConfirmationLayout(
            title: strings.text(
                target == .annual ? "subscription_confirm_switch_annual_title" : "subscription_confirm_switch_monthly_title"
            ),
            primaryTitle: strings.text(timing == .portal ? "subscription_open_portal" : "subscription_confirm_change"),
            onPrimary: { send(SubscriptionDetailsUiEventOnConfirmPlanSwitch.shared) },
            secondaryTitle: strings.text("subscription_not_now"),
            secondaryRole: nil,
            onSecondary: { send(SubscriptionDetailsUiEventOnDialogDismiss.shared) },
            note: nil
        ) {
            LabeledContent(strings.text("subscription_now"), value: strings.planName(ProPlanKind(loaded.planType)))
            LabeledContent(
                strings.text("subscription_new_plan"),
                value: [strings.planName(target), planSwitch.targetPriceText].compactMap { $0 }.joined(separator: " · ")
            )
            if let body = bodyText(timing, renewal: renewal) {
                Text(body)
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
            }
        }
    }

    private func bodyText(_ timing: PlanSwitchTimingKind, renewal: String) -> String? {
        switch timing {
        case .chargedTodayDaysAdded: strings.text("subscription_confirm_body_charged_today_days_added")
        case .chargedTodayRestRefunded: strings.text("subscription_confirm_body_charged_today_rest_refunded")
        case .switchedNowBilledAtRenewal: strings.format("subscription_confirm_body_switched_now_billed_at_renewal", renewal)
        case .atNextRenewal: strings.format("subscription_confirm_body_at_next_renewal", renewal)
        case .portal: strings.text("subscription_confirm_body_portal")
        case .unknown: nil
        }
    }
}

/// Asks before canceling: how long Pro lasts, what it loses and what stays saved. Keeping Pro is the main button;
/// the other opens the store's own sheet or page, where the cancellation ends.
struct SubscriptionCancelConfirmation: View {
    let loaded: SubscriptionDetailsUiStateLoaded
    let strings: ProText
    let send: (any SubscriptionDetailsUiEvent) -> Void

    var body: some View {
        let isPortal = SubscriptionManagementKind(loaded.management) == .portal
        let isPlay = PurchaseStoreKind(loaded.store) == .playStore
        let until = loaded.expirationDate.map { strings.dateText(kotlinIsoDateTime: $0.description) } ?? ""
        ConfirmationLayout(
            title: strings.text("subscription_cancel_title"),
            primaryTitle: strings.text("subscription_keep_pro"),
            onPrimary: { send(SubscriptionDetailsUiEventOnKeepProClick.shared) },
            secondaryTitle: strings.text(
                isPortal ? "subscription_cancel_in_portal"
                    : isPlay ? "subscription_cancel_on_google_play" : "subscription_cancel_on_app_store"
            ),
            secondaryRole: .destructive,
            onSecondary: { send(SubscriptionDetailsUiEventOnConfirmCancel.shared) },
            note: strings.text(
                isPortal ? "subscription_cancel_note_portal"
                    : isPlay ? "subscription_cancel_note_google_play" : "subscription_cancel_note_app_store"
            )
        ) {
            Text(strings.format("subscription_cancel_body", until))
                .font(.subheadline)
            ForEach(strings.proPerks(loaded.perks), id: \.self) { perk in
                Label {
                    Text(perk)
                } icon: {
                    Image(systemName: "xmark")
                        .foregroundStyle(.red)
                }
                .font(.subheadline)
            }
            Label {
                Text(strings.text("subscription_cancel_kept"))
            } icon: {
                Image(systemName: "checkmark")
                    .foregroundStyle(Color.accentColor)
            }
            .font(.subheadline)
        }
    }
}

/// A confirmation sheet: its title, what it asks about, and its two answers, the main one first.
private struct ConfirmationLayout<Content: View>: View {
    let title: String
    let primaryTitle: String
    let onPrimary: () -> Void
    let secondaryTitle: String
    let secondaryRole: ButtonRole?
    let onSecondary: () -> Void
    let note: String?
    @ViewBuilder let content: Content

    var body: some View {
        VStack(alignment: .leading, spacing: 14) {
            Text(title)
                .font(.title3.weight(.semibold))
                .frame(maxWidth: .infinity, alignment: .center)
                .multilineTextAlignment(.center)
            content
            VStack(spacing: 6) {
                Button(action: onPrimary) {
                    Text(primaryTitle)
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .controlSize(.large)
                Button(role: secondaryRole, action: onSecondary) {
                    Text(secondaryTitle)
                        .frame(maxWidth: .infinity)
                }
                .controlSize(.large)
            }
            .padding(.top, 4)
            if let note {
                Text(note)
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                    .frame(maxWidth: .infinity, alignment: .center)
                    .multilineTextAlignment(.center)
            }
        }
        .padding(24)
        .presentationDetents([.medium, .large])
        // Opaque, as `NativeSheetPresenter` draws the sheet below it.
        .presentationBackground(Color(uiColor: .systemBackground))
        .frame(minWidth: 320)
    }
}
