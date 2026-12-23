import SwiftUI
import WatchShared

/// The app's two pages, switched with the crown, and the screens that open over them.
struct WatchHomeView: View {
    private enum Page {
        case today
        case episodes
    }

    private struct CompletedDay: Identifiable {
        let day: PlanDayLocationModel

        var id: PlanDayLocationModel { day }
    }

    @Environment(\.scenePhase) private var scenePhase
    @State private var page = Page.today
    @State private var openDays: [PlanDayLocationModel] = []
    @State private var completedDay: CompletedDay?
    @State private var trackedScreen: WatchScreen?

    var body: some View {
        NavigationStack(path: $openDays) {
            TabView(selection: $page) {
                WatchTodayScreen(isVisible: visibleScreen == .today, onOpenDay: open, onDayComplete: showCompleted)
                    .tag(Page.today)
                WatchEpisodesView()
                    .tag(Page.episodes)
            }
            .tabViewStyle(.verticalPage)
            .navigationDestination(for: PlanDayLocationModel.self) { day in
                WatchDayScreen(
                    day: day,
                    onDayComplete: showCompleted,
                    onClose: { openDays.removeAll { $0 == day } }
                )
            }
        }
        .fullScreenCover(item: $completedDay) { completedDay in
            WatchDayCompleteScreen(day: completedDay.day, onClose: { self.completedDay = nil })
        }
        .onChange(of: visibleScreen, initial: true) { _, screen in
            guard let screen, screen != trackedScreen else { return }
            trackedScreen = screen
            try? WatchScreens.shared.trackScreen(screen: screen)
        }
    }

    /// None in the background: the system also starts the app there, to sync, with nobody looking.
    private var visibleScreen: WatchScreen? {
        if scenePhase == .background { return nil }
        if completedDay != nil { return .dayComplete }
        if !openDays.isEmpty { return .day }
        switch page {
        case .today: return .today
        case .episodes: return .episodes
        }
    }

    /// A second quick tap would open the same day twice, and leaving it would take two swipes.
    private func open(_ day: PlanDayLocationModel) {
        guard !openDays.contains(day) else { return }
        openDays.append(day)
    }

    private func showCompleted(_ day: PlanDayLocationModel) {
        completedDay = CompletedDay(day: day)
    }
}
