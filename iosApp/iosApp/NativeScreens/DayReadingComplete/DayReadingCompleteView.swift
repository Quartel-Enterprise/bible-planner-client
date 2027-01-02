import Shared
import SwiftUI

/// Shown when the last chapter of a plan day is read: congratulates the reader and offers that day's study.
struct DayReadingCompleteView: View {
    let model: DayReadingCompleteScreenModel
    @State private var localization = NativeLocalization.current()
    /// The day's passages as the study is generated with them ("Genesis 1-3, Mark 1"), from the shared resources.
    @State private var readingLabel: String?

    var body: some View {
        let strings = DayReadingCompleteText(localization: localization)
        let loaded = model.state as? DayReadingCompleteUiStateLoaded
        NavigationStack {
            Group {
                if let loaded {
                    DayReadingCompleteContent(
                        state: loaded,
                        readingLabel: readingLabel,
                        strings: strings,
                        onEvent: model.send
                    )
                } else {
                    ProgressView()
                        .frame(maxWidth: .infinity, maxHeight: .infinity)
                }
            }
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    SheetCloseButton(label: strings.text("close")) {
                        model.send(DayReadingCompleteUiEventOnDismiss.shared)
                    }
                }
            }
        }
        .alert(strings.text("offline_message"), isPresented: Binding(
            get: { model.isOfflineAlertShown },
            set: { model.isOfflineAlertShown = $0 }
        )) {
            Button(strings.text("ok"), role: .cancel) {}
        }
        .environment(\.locale, localization.locale)
        // Keyed by the language too, so the book names in the label follow an in-app language change.
        .task(id: loaded.map { DayReadingLabel.passageKeys($0) + [localization.languageTag] }) {
            guard let loaded else { return }
            readingLabel = await DayReadingLabel.loadReadingLabel(loaded, logTag: "DAY_READING_COMPLETE")
        }
        .followingAppLanguage($localization)
    }

}

private struct DayReadingCompleteContent: View {
    private let bodyMaxWidth: CGFloat = 340

    let state: DayReadingCompleteUiStateLoaded
    let readingLabel: String?
    let strings: DayReadingCompleteText
    let onEvent: (any DayReadingCompleteUiEvent) -> Void
    #if os(iOS)
    @Environment(NativePresentation.self) private var presentation
    #endif

    var body: some View {
        let dayLabel = strings.dayLabel(state)
        let label = readingLabel ?? ""
        ScrollView {
            VStack(spacing: 8) {
                Image(systemName: "checkmark.circle.fill")
                    .font(.system(size: 44))
                    .foregroundStyle(Color.accentColor)
                    .accessibilityHidden(true)
                Text(strings.kicker(dayLabel: dayLabel))
                    .font(.caption.weight(.bold))
                    .tracking(0.5)
                    .foregroundStyle(Color.accentColor)
                    .padding(.top, 4)
                Text(strings.title(state, readingLabel: label, dayLabel: dayLabel))
                    .font(.title3.weight(.semibold))
                    .accessibilityAddTraits(.isHeader)
                Text(strings.body(state, dayLabel: dayLabel))
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                    .frame(maxWidth: bodyMaxWidth)
                studyCard(dayLabel: dayLabel, readingLabel: label)
                    .padding(.top, 8)
                // By the timing alone, as the Compose sheet words the button, even when the planned day is unknown.
                ctaSection(isToday: DayTimingKind(state.timing) == .onTime, readingLabel: readingLabel)
                    .padding(.top, 6)
                Button(strings.text("never_show")) {
                    onEvent(DayReadingCompleteUiEventOnNeverShowAgainClick.shared)
                }
                .font(.footnote)
                .foregroundStyle(.secondary)
                .padding(.top, 4)
                // Under the button that hides the study suggestion, which would otherwise read as the reminder's.
                ReadingReminderOfferCard(offer: state.reminderOffer, strings: strings, onEvent: onEvent)
                    .padding(.top, 12)
            }
            .multilineTextAlignment(.center)
            .frame(maxWidth: 480)
            .frame(maxWidth: .infinity)
            .padding(.horizontal, 22)
            .padding(.bottom, 24)
        }
        // As tall as it all: half the screen would leave the reminder's offer out of sight.
        #if os(iOS)
        .reportsSheetContentHeight(to: presentation)
        #endif
    }

    private func studyCard(dayLabel: String?, readingLabel: String) -> some View {
        DayReadingCardRow(
            symbol: "sparkles",
            title: strings.cardTitle(dayLabel: dayLabel),
            subtitle: strings.cardSubtitle(readingLabel: readingLabel, chapterCount: state.chapterCount)
        )
        .dayReadingCardBackground()
    }

    /// The study button once the study's plan and the reading label have loaded, and the free analyses left.
    @ViewBuilder
    private func ctaSection(isToday: Bool, readingLabel: String?) -> some View {
        if let cta = NativeLoadable.shared.valueOrNull(loadable: state.ctaState) as? any StudyCtaState,
           let readingLabel {
            Button {
                onEvent(DayReadingCompleteUiEventOnCtaClick(readingLabel: readingLabel))
            } label: {
                Label(strings.ctaTitle(cta, isToday: isToday), systemImage: strings.ctaSymbol(cta))
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .controlSize(.large)
            if let hint = strings.hint(cta) {
                Label(hint, systemImage: "bolt.fill")
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                    .padding(.top, 4)
            }
        } else {
            ProgressView()
                .frame(maxWidth: .infinity, minHeight: 50)
        }
    }
}
