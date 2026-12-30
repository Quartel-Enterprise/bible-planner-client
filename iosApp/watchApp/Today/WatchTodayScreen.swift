import SwiftUI
import WatchShared

struct WatchTodayScreen: View {
    /// A reading marked on this page may only be saved once another one is shown. "Day complete" waits for this one.
    let isVisible: Bool
    let nowPlaying: (any WatchNowPlayingModel)?
    let onOpenNowPlaying: () -> Void
    let onOpenDay: (PlanDayLocationModel) -> Void
    let onOpenReader: (PlanDayLocationModel) -> Void
    let onOpenListening: (PlanDayLocationModel) -> Void
    let onDayComplete: (PlanDayLocationModel) -> Void

    @State private var openOnIphoneResult: WatchOpenOnIphoneResult?

    var body: some View {
        WatchPresenterView(
            isVisible: isVisible,
            createHolder: { try WatchScreens.shared.createToday() },
            onAction: handle
        ) { uiState, presenter in
            WatchTodayView(
                uiState: uiState,
                nowPlaying: nowPlaying,
                onOpenNowPlaying: onOpenNowPlaying,
                onEvent: presenter.onEvent
            )
        }
        .openOnIphoneResult($openOnIphoneResult)
    }

    private func handle(_ action: any WatchTodayUiAction) {
        switch action {
        case let action as WatchTodayUiActionOpenDay: onOpenDay(action.day)
        case let action as WatchTodayUiActionOpenReader: onOpenReader(action.day)
        case let action as WatchTodayUiActionOpenListening: onOpenListening(action.day)
        case let action as WatchTodayUiActionShowDayComplete: onDayComplete(action.day)
        case let action as WatchTodayUiActionShowOpenOnPhoneResult:
            openOnIphoneResult = WatchOpenOnIphoneResult(result: action.result, note: "plan_on_iphone")
        default: break
        }
    }
}

private struct WatchTodayView: View {
    let uiState: any WatchTodayUiState
    let nowPlaying: (any WatchNowPlayingModel)?
    let onOpenNowPlaying: () -> Void
    let onEvent: (any WatchTodayUiEvent) -> Void

    var body: some View {
        switch uiState {
        case let state as WatchTodayUiStateReading: reading(state)
        case let state as WatchTodayUiStateUpToDate: upToDate(state)
        case let state as WatchTodayUiStatePlanDone: planDone(state)
        default: ProgressView()
        }
    }

    private func reading(_ state: WatchTodayUiStateReading) -> some View {
        WatchButtonPage(
            buttonText: WatchText.text("mark_as_read"),
            emphasis: .primary,
            onButtonClick: { onEvent(WatchTodayUiEventOnMarkAsReadClick.shared) }
        ) {
            WatchNowPlayingLine(nowPlaying: nowPlaying, onClick: onOpenNowPlaying) {
                offlineLabel(queuedMarks: state.queuedMarks)
                WatchKicker(text: WatchText.kicker(of: state.mode))
            }
            readingTitle(WatchScreens.shared.getReadingLabel(passages: state.passages))
            HStack(spacing: 6) {
                dayButton(state)
                if state.mode == .behind { overdueBadge }
            }
            // Without the icons on a small watch, and under each other with a large text.
            ViewThatFits(in: .horizontal) {
                HStack(spacing: 6) { readingButtons }
                HStack(spacing: 6) { readingButtons }
                    .labelStyle(.titleOnly)
                VStack(alignment: .leading, spacing: 6) { readingButtons }
            }
            .padding(.top, 4)
            queuedMarksLabel(state.queuedMarks)
        }
    }

    /// Smaller when it needs a second line, which on a small watch would push the other actions off the page.
    private func readingTitle(_ text: String) -> some View {
        ViewThatFits(in: .horizontal) {
            Text(text)
                .font(.title2.bold())
                .lineLimit(1)
            Text(text)
                .font(.title3.bold())
        }
    }

    @ViewBuilder private var readingButtons: some View {
        WatchSmallButton(onClick: { onEvent(WatchTodayUiEventOnReadClick.shared) }) {
            Label(WatchText.text("read"), systemImage: "book").frame(maxWidth: .infinity)
        }
        WatchSmallButton(onClick: { onEvent(WatchTodayUiEventOnListenClick.shared) }) {
            Label(WatchText.text("listen"), systemImage: "headphones").frame(maxWidth: .infinity)
        }
    }

    private func dayButton(_ state: WatchTodayUiStateReading) -> some View {
        Button {
            onEvent(WatchTodayUiEventOnDayClick.shared)
        } label: {
            HStack(spacing: 2) {
                Text(WatchText.dayLabel(of: state))
                Image(systemName: "chevron.forward")
                    .imageScale(.small)
                    .foregroundStyle(.tertiary)
                    .accessibilityHidden(true)
            }
            .font(.footnote)
            .foregroundStyle(.secondary)
            .padding(.vertical, 6)
            .contentShape(.rect)
        }
        .buttonStyle(.plain)
    }

    private var overdueBadge: some View {
        Text(WatchText.text("overdue"))
            .font(.caption2.weight(.semibold))
            .foregroundStyle(.secondary)
            .padding(.horizontal, 7)
            .overlay { Capsule().strokeBorder(.tertiary) }
    }

    private func upToDate(_ state: WatchTodayUiStateUpToDate) -> some View {
        WatchButtonPage(
            buttonText: WatchText.text("read_ahead"),
            emphasis: .secondary,
            onButtonClick: { onEvent(WatchTodayUiEventOnReadAheadClick.shared) }
        ) {
            WatchNowPlayingLine(nowPlaying: nowPlaying, onClick: onOpenNowPlaying) {
                offlineLabel(queuedMarks: state.queuedMarks)
                WatchKicker(text: WatchText.kicker(of: state.mode))
            }
            Text(WatchText.nextDayLabel(of: state))
                .font(.title3.bold())
            Text(WatchScreens.shared.getReadingLabel(passages: state.nextPassages))
                .font(.footnote)
                .foregroundStyle(.secondary)
            if hasQueuedMarks(state.queuedMarks) {
                queuedMarksLabel(state.queuedMarks)
            } else if state.streakDays > 0, nowPlaying == nil {
                // With a large text, both make the page scroll, and the crown then scrolls it instead of changing the page.
                WatchStreakLabel(days: Int(state.streakDays))
                    .padding(.top, 8)
            }
        }
    }

    private func planDone(_ state: WatchTodayUiStatePlanDone) -> some View {
        WatchButtonPage(
            buttonText: WatchText.text("read_on_iphone"),
            emphasis: .secondary,
            onButtonClick: { onEvent(WatchTodayUiEventOnOpenOnPhoneClick.shared) }
        ) {
            WatchNowPlayingLine(nowPlaying: nowPlaying, onClick: onOpenNowPlaying) {
                offlineLabel(queuedMarks: state.queuedMarks)
                Image(systemName: "trophy")
                    .font(.title2)
                    .foregroundStyle(.tint)
                    .accessibilityHidden(true)
            }
            Text(WatchText.text("plan_done_title"))
                .font(.title3.bold())
            Text(WatchText.text("plan_done_days", Int(state.totalDays), Int(state.totalDays)))
                .foregroundStyle(.secondary)
            Text(WatchText.text("plan_done_note"))
                .foregroundStyle(.secondary)
                .padding(.top, 4)
            queuedMarksLabel(state.queuedMarks)
        }
    }

    /// The queue is only known, and only matters, without a connection.
    @ViewBuilder private func offlineLabel(queuedMarks: KotlinInt?) -> some View {
        if queuedMarks != nil {
            HStack(spacing: 4) {
                Image(systemName: "wifi.slash")
                    .accessibilityHidden(true)
                Text(WatchText.text("offline"))
            }
            .font(.caption2)
            .foregroundStyle(.secondary)
            .padding(.bottom, 4)
        }
    }

    @ViewBuilder private func queuedMarksLabel(_ queuedMarks: KotlinInt?) -> some View {
        if let queuedMarks, hasQueuedMarks(queuedMarks) {
            Text(WatchText.text("queued_marks", Int(queuedMarks.intValue)))
                .font(.footnote.weight(.semibold))
                .padding(.top, 6)
        }
    }

    private func hasQueuedMarks(_ queuedMarks: KotlinInt?) -> Bool {
        (queuedMarks?.intValue ?? 0) > 0
    }
}
