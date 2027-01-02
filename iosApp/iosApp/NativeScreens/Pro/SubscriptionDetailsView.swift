import Shared
import StoreKit
import SwiftUI

/// Asks the view for Apple's subscriptions sheet, which the ViewModel opens to cancel or reactivate a plan.
@Observable
final class AppleSubscriptionsRequest {
    var isPresented = false
    /// While a confirmation sheet shows, or is still going away, Apple's sheet waits: SwiftUI won't present a second
    /// sheet from the same view until the first one has finished dismissing.
    var isConfirmationShown = false
    private var isWaiting = false

    func request() {
        if isConfirmationShown {
            isWaiting = true
        } else {
            isPresented = true
        }
    }

    func confirmationDidDismiss() {
        isConfirmationShown = false
        if isWaiting {
            isWaiting = false
            isPresented = true
        }
    }
}

/// The Pro subscription: its plan and dates, switching to the other plan and canceling, which end in the App Store,
/// and for one bought elsewhere, where it can be managed.
struct SubscriptionDetailsView: View {
    let model: NativeScreenModel<
        SubscriptionDetailsViewModel,
        any SubscriptionDetailsUiState,
        any SubscriptionDetailsUiEvent
    >
    let appleSubscriptions: AppleSubscriptionsRequest
    let onClose: () -> Void
    /// Read once: the sheet covers the screen, so the app language screen can't open while it shows.
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = ProText(localization: localization)
        NavigationStack {
            Group {
                if let loaded = model.state as? SubscriptionDetailsUiStateLoaded {
                    details(loaded, strings: strings)
                } else if let free = model.state as? SubscriptionDetailsUiStateFree {
                    freeContent(free, strings: strings)
                } else {
                    ProgressView()
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                }
            }
            .sheetNavigationTitle(strings.text("subscription_title"))
            .inlineNavigationTitle()
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    SheetCloseButton(label: strings.text("close"), action: onClose)
                }
            }
        }
        .environment(\.locale, localization.locale)
        .appleSubscriptionsSheet(appleSubscriptions)
    }

    // MARK: Loaded

    private func details(_ loaded: SubscriptionDetailsUiStateLoaded, strings: ProText) -> some View {
        let management = SubscriptionManagementKind(loaded.management)
        let isManagedHere = management == .inApp || management == .portal
        let canAct = !loaded.isOffline && !loaded.isBusy
        return List {
            statusSection(loaded, management: management, strings: strings)
            if loaded.isOffline && isManagedHere {
                noticeSection(systemImage: "wifi.slash", text: strings.text("subscription_offline_banner"))
            }
            if let failedPayment = loaded.failedPayment {
                paymentFailedSection(failedPayment, isProEnded: false, isEnabled: canAct, strings: strings)
            }
            if let pending = loaded.pendingChange {
                Section {
                    noticeLabel(
                        systemImage: "clock",
                        text: strings.format(
                            ProPlanKind(pending.targetPlan) == .annual
                                ? "subscription_pending_banner_annual"
                                : "subscription_pending_banner_monthly",
                            strings.dateText(kotlinIsoDateTime: pending.effectiveDate.description)
                        )
                    )
                    Button(strings.text("subscription_undo_change")) {
                        model.send(SubscriptionDetailsUiEventOnUndoPlanChangeClick.shared)
                    }
                    .disabled(!canAct)
                }
            }
            if isCanceled(loaded, management: management) && isManagedHere {
                Section {
                    if let expiration = loaded.expirationDate {
                        noticeLabel(
                            systemImage: "info.circle",
                            text: strings.format(
                                "subscription_canceled_banner",
                                strings.dateText(kotlinIsoDateTime: expiration.description)
                            )
                        )
                    }
                    manageButton(strings.text("subscription_reactivate"), isEnabled: canAct)
                }
            }
            elsewhereSection(loaded, management: management, strings: strings)
            if let planSwitch = loaded.planSwitch {
                switchSection(loaded, planSwitch: planSwitch, canAct: canAct, strings: strings)
            }
            if isManagedHere {
                manageSection(loaded, canAct: canAct, strings: strings)
            }
        }
        .groupedList()
        .sheet(isPresented: dialogBinding(loaded), onDismiss: appleSubscriptions.confirmationDidDismiss) {
            confirmationSheet(loaded, strings: strings)
                .onAppear { appleSubscriptions.isConfirmationShown = true }
        }
    }

    private func isCanceled(_ loaded: SubscriptionDetailsUiStateLoaded, management: SubscriptionManagementKind) -> Bool {
        // A failed payment says more than the renewal turned off, which a store may do because of it.
        !loaded.willRenew && management != .granted && loaded.failedPayment == nil
    }

    private func statusSection(
        _ loaded: SubscriptionDetailsUiStateLoaded,
        management: SubscriptionManagementKind,
        strings: ProText
    ) -> some View {
        let isGranted = management == .granted
        let canceled = isCanceled(loaded, management: management)
        let isPaymentFailed = loaded.failedPayment != nil
        let chipKey = isPaymentFailed ? "payment_failed" : canceled ? "subscription_canceled" : "subscription_active"
        let chipColor = isPaymentFailed || canceled ? Color.red : Color.accentColor
        return Section {
            HStack(spacing: 12) {
                Image(systemName: "checkmark.seal.fill")
                    .font(.title2)
                    .foregroundStyle(Color.accentColor)
                    .accessibilityHidden(true)
                VStack(alignment: .leading, spacing: 2) {
                    Text(isGranted
                        ? strings.text("subscription_granted_title")
                        : strings.proPlanText(ProPlanKind(loaded.planType)))
                        .font(.headline)
                    if isGranted {
                        Text(strings.text("subscription_granted_price"))
                            .font(.subheadline)
                            .foregroundStyle(.secondary)
                    }
                }
                Spacer(minLength: 8)
                Text(strings.text(chipKey))
                    .font(.footnote.weight(.semibold))
                    .padding(.horizontal, 10)
                    .padding(.vertical, 4)
                    .foregroundStyle(chipColor)
                    .background(Capsule().fill(chipColor.opacity(0.12)))
            }
            if loaded.isEndless {
                LabeledContent(strings.text("subscription_validity"), value: strings.text("subscription_no_end_date"))
            }
            if let expiration = loaded.expirationDate {
                LabeledContent(
                    strings.text(
                        isGranted
                            ? "subscription_valid_until"
                            : canceled || isPaymentFailed ? "subscription_pro_until" : "subscription_renews"
                    ),
                    value: strings.dateText(kotlinIsoDateTime: expiration.description)
                )
            }
            if let pending = loaded.pendingChange {
                LabeledContent(
                    strings.format(
                        "subscription_pending_row_label",
                        strings.dateText(kotlinIsoDateTime: pending.effectiveDate.description)
                    ),
                    value: strings.planName(ProPlanKind(pending.targetPlan))
                )
            }
            if let purchase = loaded.purchaseDate {
                LabeledContent(
                    strings.text(isGranted ? "subscription_since" : "subscription_purchase_date"),
                    value: strings.dateText(kotlinIsoDateTime: purchase.description)
                )
            }
            if let store = PurchaseStoreKind(loaded.store) {
                LabeledContent(strings.text("subscription_origin"), value: strings.storeText(store))
            }
        }
    }

    /// Where a subscription this app can't change is managed: Google Play's page opens in the browser, the other
    /// Apple app's subscription is in this device's Apple subscriptions, and the website's in its customer portal.
    @ViewBuilder
    private func elsewhereSection(
        _ loaded: SubscriptionDetailsUiStateLoaded,
        management: SubscriptionManagementKind,
        strings: ProText
    ) -> some View {
        if let keys = elsewhereKeys(management) {
            Section {
                noticeLabel(systemImage: "info.circle", text: strings.text(keys.text))
                if let buttonKey = keys.button, loaded.hasManagePage {
                    manageButton(strings.text(buttonKey), isEnabled: !loaded.isOffline)
                }
            }
        }
    }

    private func elsewhereKeys(_ management: SubscriptionManagementKind) -> (text: String, button: String?)? {
        switch management {
        case .granted: ("subscription_granted_banner", nil)
        case .website: ("subscription_website_banner", "subscription_manage_on_website")
        case .googlePlay: ("subscription_google_play_banner", "subscription_open_google_play")
        case .appStoreOtherApp: ("subscription_app_store_other_app_banner", "subscription_apple_subscriptions")
        case .appStoreElsewhere: ("subscription_app_store_elsewhere_banner", nil)
        case .inApp, .portal: nil
        }
    }

    /// Moving to the annual plan saves money, so it is the prominent button; moving to the monthly one is not.
    private func switchSection(
        _ loaded: SubscriptionDetailsUiStateLoaded,
        planSwitch: PlanSwitchUiModel,
        canAct: Bool,
        strings: ProText
    ) -> some View {
        let target = ProPlanKind(planSwitch.targetPlan)
        let toAnnual = target == .annual
        return Section {
            VStack(alignment: .leading, spacing: 10) {
                HStack(spacing: 8) {
                    Text(strings.planName(target))
                        .font(.headline)
                    if toAnnual, let savings = planSwitch.savingsPercent {
                        Text(strings.format("subscription_save_percent", savings.intValue))
                            .font(.caption.weight(.semibold))
                            .padding(.horizontal, 8)
                            .padding(.vertical, 3)
                            .foregroundStyle(Color.accentColor)
                            .background(Capsule().fill(Color.accentColor.opacity(0.12)))
                    }
                }
                if let price = planSwitch.targetPriceText {
                    Text(strings.format(toAnnual ? "subscription_price_per_year" : "subscription_price_per_month", price))
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                }
                switchButton(
                    title: strings.text(toAnnual ? "subscription_switch_to_annual" : "subscription_switch_to_monthly"),
                    isProminent: toAnnual,
                    isBusy: loaded.isBusy
                )
                .disabled(!canAct)
                if let note = timingNote(planSwitch, renewal: loaded.expirationDate?.description, strings: strings) {
                    Text(note)
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
            }
            .padding(.vertical, 4)
        } header: {
            Text(strings.text("subscription_change_plan"))
        }
    }

    @ViewBuilder
    private func switchButton(title: String, isProminent: Bool, isBusy: Bool) -> some View {
        let label = Group {
            if isBusy {
                ProgressView()
            } else {
                Text(title)
            }
        }
        .frame(maxWidth: .infinity)
        let action = { model.send(SubscriptionDetailsUiEventOnSwitchPlanClick.shared) }
        if isProminent {
            Button(action: action) { label }
                .buttonStyle(.borderedProminent)
                .controlSize(.large)
        } else {
            Button(action: action) { label }
                .buttonStyle(.bordered)
                .controlSize(.large)
        }
    }

    private func timingNote(_ planSwitch: PlanSwitchUiModel, renewal: String?, strings: ProText) -> String? {
        let renewalText = renewal.map { strings.dateText(kotlinIsoDateTime: $0) } ?? ""
        return switch PlanSwitchTimingKind(planSwitch.timing) {
        case .chargedTodayDaysAdded: strings.text("subscription_note_charged_today_days_added")
        case .chargedTodayRestRefunded: strings.text("subscription_note_charged_today_rest_refunded")
        case .switchedNowBilledAtRenewal: strings.format("subscription_note_switched_now_billed_at_renewal", renewalText)
        case .atNextRenewal: strings.format("subscription_note_at_next_renewal", renewalText)
        case .portal: strings.text("subscription_note_portal")
        case .unknown: nil
        }
    }

    private func manageSection(_ loaded: SubscriptionDetailsUiStateLoaded, canAct: Bool, strings: ProText) -> some View {
        Section {
            if loaded.willRenew {
                Button(role: .destructive) {
                    model.send(SubscriptionDetailsUiEventOnCancelSubscriptionClick.shared)
                } label: {
                    Label(strings.text("subscription_cancel_subscription"), systemImage: "xmark.circle")
                }
                .disabled(!canAct)
            }
        } header: {
            if loaded.willRenew {
                Text(strings.text("subscription_manage_section"))
            }
        } footer: {
            if let key = billedByKey(PurchaseStoreKind(loaded.store)) {
                Text(strings.text(key))
            }
        }
    }

    private func billedByKey(_ store: PurchaseStoreKind?) -> String? {
        switch store {
        case .appStore: "subscription_billed_by_app_store"
        case .playStore: "subscription_billed_by_google_play"
        case .web: "subscription_billed_by_website"
        case nil: nil
        }
    }

    private func paymentFailedSection(
        _ failedPayment: FailedPaymentUiModel,
        isProEnded: Bool,
        isEnabled: Bool,
        strings: ProText
    ) -> some View {
        Section {
            noticeLabel(
                systemImage: "exclamationmark.circle",
                text: strings.paymentFailedText(
                    isProEnded: isProEnded,
                    kotlinIsoEndDate: failedPayment.proEndDate?.description
                ),
                tint: .red
            )
            if failedPayment.hasPaymentPage {
                pageButton(
                    strings.text("payment_failed_update"),
                    isEnabled: isEnabled,
                    event: SubscriptionDetailsUiEventOnUpdatePaymentClick.shared
                )
            }
        }
    }

    private func manageButton(_ title: String, isEnabled: Bool) -> some View {
        pageButton(title, isEnabled: isEnabled, event: SubscriptionDetailsUiEventOnManageSubscriptionClick.shared)
    }

    /// A button that leaves for a store's page or the portal.
    private func pageButton(
        _ title: String,
        isEnabled: Bool,
        event: any SubscriptionDetailsUiEvent
    ) -> some View {
        Button {
            model.send(event)
        } label: {
            HStack {
                Text(title)
                Spacer(minLength: 8)
                Image(systemName: "arrow.up.forward")
                    .font(.footnote.weight(.semibold))
                    .foregroundStyle(.secondary)
                    .accessibilityHidden(true)
            }
            .contentShape(Rectangle())
        }
        .disabled(!isEnabled)
    }

    private func noticeSection(systemImage: String, text: String) -> some View {
        Section {
            noticeLabel(systemImage: systemImage, text: text)
        }
    }

    private func noticeLabel(systemImage: String, text: String, tint: Color = .accentColor) -> some View {
        Label {
            Text(text)
                .font(.subheadline)
        } icon: {
            Image(systemName: systemImage)
                .foregroundStyle(tint)
        }
    }

    // MARK: Confirmations

    private func dialogBinding(_ loaded: SubscriptionDetailsUiStateLoaded) -> Binding<Bool> {
        Binding(
            get: { loaded.dialog != nil },
            set: { isPresented in
                if !isPresented {
                    model.send(SubscriptionDetailsUiEventOnDialogDismiss.shared)
                }
            }
        )
    }

    @ViewBuilder
    private func confirmationSheet(_ loaded: SubscriptionDetailsUiStateLoaded, strings: ProText) -> some View {
        if loaded.dialog?.name == "CONFIRM_CANCEL" {
            SubscriptionCancelConfirmation(loaded: loaded, strings: strings, send: model.send)
        } else if let planSwitch = loaded.planSwitch {
            SubscriptionSwitchConfirmation(loaded: loaded, planSwitch: planSwitch, strings: strings, send: model.send)
        }
    }

    // MARK: Free

    private func freeContent(_ free: SubscriptionDetailsUiStateFree, strings: ProText) -> some View {
        List {
            if let failedPayment = free.failedPayment {
                paymentFailedSection(failedPayment, isProEnded: true, isEnabled: true, strings: strings)
            }
            Section {
                VStack(alignment: .leading, spacing: 10) {
                    Text(strings.text("subscription_free_kicker"))
                        .font(.footnote.weight(.semibold))
                        .foregroundStyle(Color.accentColor)
                    Text(strings.text("subscription_free_title"))
                        .font(.title.bold())
                    Text(strings.text("subscription_free_subtitle"))
                        .foregroundStyle(.secondary)
                    ForEach(strings.proPerks(free.perks), id: \.self) { perk in
                        Label(perk, systemImage: "checkmark")
                            .font(.subheadline)
                    }
                    Button {
                        model.send(SubscriptionDetailsUiEventOnSeeProClick.shared)
                    } label: {
                        Text(strings.text("subscription_see_pro"))
                            .frame(maxWidth: .infinity)
                    }
                    .buttonStyle(.borderedProminent)
                    .controlSize(.large)
                    .padding(.top, 6)
                }
                .padding(.vertical, 6)
            }
        }
        .groupedList()
    }
}

private extension View {
    /// Apple's own sheet to manage the subscription: in the app on iOS, and on the Mac from macOS 27.3, where the
    /// App Store's subscriptions page opens before that.
    @ViewBuilder
    func appleSubscriptionsSheet(_ request: AppleSubscriptionsRequest) -> some View {
        #if os(iOS)
        manageSubscriptionsSheet(isPresented: Binding(
            get: { request.isPresented },
            set: { request.isPresented = $0 }
        ))
        #else
        onChange(of: request.isPresented) { _, isPresented in
            guard isPresented else { return }
            request.isPresented = false
            MacAppleSubscriptions.show()
        }
        #endif
    }
}

#if os(macOS)
enum MacAppleSubscriptions {
    static func show() {
        if #available(macOS 27.3, *), let window = NSApp.keyWindow {
            Task { @MainActor in
                do {
                    try await AppStore.showManageSubscriptions(from: window)
                } catch {
                    openPage()
                }
            }
        } else {
            openPage()
        }
    }

    private static func openPage() {
        if let url = URL(string: "https://apps.apple.com/account/subscriptions") {
            PlatformActions.open(url)
        }
    }
}
#endif
