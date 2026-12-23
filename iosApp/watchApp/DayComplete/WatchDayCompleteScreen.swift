import SwiftUI
import WatchShared

/// Celebrates the day just completed. Its presenter closes it after a moment.
struct WatchDayCompleteScreen: View {
    let day: PlanDayLocationModel
    let onClose: () -> Void

    var body: some View {
        WatchPresenterView(
            createHolder: { try WatchScreens.shared.createDayComplete(day: day) },
            onAction: { (_: any WatchDayCompleteUiAction) in onClose() }
        ) { uiState, _ in
            if let state = uiState as? WatchDayCompleteUiStateLoaded {
                WatchDayCompleteView(state: state)
                    .toolbar(.hidden, for: .navigationBar)
                    .onTapGesture(perform: onClose)
            } else {
                ProgressView()
            }
        }
    }
}

private struct WatchDayCompleteView: View {
    let state: WatchDayCompleteUiStateLoaded

    @Environment(\.colorSchemeContrast) private var contrast

    var body: some View {
        ScrollView {
            VStack(spacing: 2) {
                Image(systemName: "checkmark")
                    .font(.title2.bold())
                    .foregroundStyle(contrast == .increased ? .black : .white)
                    .frame(width: 52, height: 52)
                    .background(.tint, in: .circle)
                    .padding(.bottom, 6)
                    .accessibilityHidden(true)
                if state.timing == .onTime {
                    WatchKicker(text: WatchText.text("day_complete_kicker"))
                }
                Text(title)
                    .font(.headline)
                if state.streakDays > 0 {
                    WatchStreakLabel(days: Int(state.streakDays))
                        .padding(.top, 6)
                }
            }
            .multilineTextAlignment(.center)
            .frame(maxWidth: .infinity)
        }
        .scrollBounceBehavior(.basedOnSize)
        .defaultScrollAnchor(.center)
    }

    private var title: String {
        let reading = WatchScreens.shared.getReadingLabel(passages: state.passages)
        switch state.timing {
        case .overdue: return WatchText.text("day_complete_title_overdue", reading)
        case .early: return WatchText.text("day_complete_title_early", reading)
        default: return WatchText.text("day_complete_title_on_time", reading)
        }
    }
}
