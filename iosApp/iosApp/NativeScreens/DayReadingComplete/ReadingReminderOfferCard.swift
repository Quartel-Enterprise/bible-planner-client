import Shared
import SwiftUI

/// Offers the daily reading reminder under the day's study, then tells how the answer ended.
struct ReadingReminderOfferCard: View {
    let offer: any ReadingReminderOfferUiState
    let strings: DayReadingCompleteText
    let onEvent: (any DayReadingCompleteUiEvent) -> Void

    var body: some View {
        if let offered = offer as? ReadingReminderOfferUiStateOffered {
            card(
                symbol: "bell",
                title: strings.text("reminder_title"),
                description: strings.format("reminder_description", timeText(offered.time))
            ) {
                buttons
            }
        } else if let turnedOn = offer as? ReadingReminderOfferUiStateTurnedOn {
            result(
                symbol: "bell.badge",
                title: strings.format("reminder_on_title", timeText(turnedOn.time)),
                description: strings.text("reminder_on_description")
            )
        } else if offer is ReadingReminderOfferUiStateNotAllowed {
            result(
                symbol: "bell.slash",
                title: strings.text("reminder_not_allowed_title"),
                description: strings.text("reminder_not_allowed_description")
            )
        }
    }

    private var buttons: some View {
        // Side by side where they fit, one over the other with large text.
        ViewThatFits(in: .horizontal) {
            HStack(spacing: 16) {
                Spacer(minLength: 0)
                declineButton
                acceptButton
            }
            VStack(alignment: .trailing, spacing: 12) {
                acceptButton
                declineButton
            }
            .frame(maxWidth: .infinity, alignment: .trailing)
        }
        .font(.subheadline)
    }

    private var declineButton: some View {
        Button(strings.text("reminder_decline")) {
            onEvent(DayReadingCompleteUiEventOnReminderDeclineClick.shared)
        }
        .buttonStyle(.borderless)
    }

    private var acceptButton: some View {
        Button(strings.text("reminder_accept")) {
            onEvent(DayReadingCompleteUiEventOnReminderAcceptClick.shared)
        }
        .buttonStyle(.bordered)
    }

    private func timeText(_ time: Kotlinx_datetimeLocalTime) -> String {
        ReadingReminderTime(time).text(locale: strings.locale)
    }

    private func result(symbol: String, title: String, description: String) -> some View {
        card(symbol: symbol, title: title, description: description) { EmptyView() }
            .onAppear { AccessibilityNotification.Announcement("\(title). \(description)").post() }
    }

    private func card(
        symbol: String,
        title: String,
        description: String,
        @ViewBuilder actions: () -> some View
    ) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            DayReadingCardRow(symbol: symbol, title: title, subtitle: description)
            actions()
        }
        .dayReadingCardBackground()
    }
}

/// The symbol, title and subtitle of a card of the day reading complete sheet.
struct DayReadingCardRow: View {
    let symbol: String
    let title: String
    let subtitle: String

    var body: some View {
        HStack(spacing: 12) {
            Image(systemName: symbol)
                .font(.title3)
                .foregroundStyle(Color.accentColor)
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 2) {
                Text(title)
                    .font(.subheadline.weight(.semibold))
                Text(subtitle)
                    .font(.footnote)
                    .foregroundStyle(.secondary)
            }
            .multilineTextAlignment(.leading)
            Spacer(minLength: 0)
        }
        .accessibilityElement(children: .combine)
    }
}

extension View {
    func dayReadingCardBackground() -> some View {
        padding(.horizontal, 14)
            .padding(.vertical, 12)
            .background(
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .fill(Color(uiColor: .secondarySystemBackground))
            )
    }
}
