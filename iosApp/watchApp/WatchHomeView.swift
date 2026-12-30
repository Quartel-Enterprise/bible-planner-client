import SwiftUI
import WatchShared

/// The app's two pages, switched with the crown, and the screens that open over them.
struct WatchHomeView: View {
    private enum Route: Hashable {
        case day(PlanDayLocationModel)
        case reader(WatchReadingRoute)
        case listening(WatchReadingRoute)
        case episodeList
        case episode(WatchEpisodeRoute)
        case chapter(WatchChapterRoute)
        case bibleVersion
    }

    private struct CompletedDay: Identifiable {
        let day: PlanDayLocationModel

        var id: PlanDayLocationModel { day }
    }

    @Environment(\.scenePhase) private var scenePhase
    @State private var page = WatchHomePage.today
    @State private var routes: [Route] = []
    @State private var completedDay: CompletedDay?
    @State private var trackedScreen: WatchScreen?
    @State private var nowPlayingModel: WatchPresenterModel<
        WatchNowPlayingPresenter,
        WatchNowPlayingState,
        WatchNowPlayingUiAction
    >?

    var body: some View {
        NavigationStack(path: $routes) {
            // Not inside a WatchPresenterView: without what is playing, the pages only lose its button.
            pages(
                nowPlaying: nowPlayingModel?.uiState?.nowPlaying,
                onOpenNowPlaying: { nowPlayingModel?.presenter?.onEvent(event: WatchNowPlayingUiEventOnClick.shared) }
            )
            .navigationDestination(for: Route.self) { route in
                // With its own identity, the next chapter gets a presenter of its own and starts from the top.
                destination(of: route).id(route)
            }
        }
        .fullScreenCover(item: $completedDay) { completedDay in
            WatchDayCompleteScreen(day: completedDay.day, onClose: { self.completedDay = nil })
        }
        .onChange(of: scenePhase == .background, initial: true) { _, isInBackground in
            followNowPlaying(!isInBackground)
        }
        .onChange(of: visibleScreen, initial: true) { _, screen in
            guard let screen, screen != trackedScreen else { return }
            trackedScreen = screen
            try? WatchScreens.shared.trackScreen(screen: screen)
        }
    }

    private func pages(
        nowPlaying: (any WatchNowPlayingModel)?,
        onOpenNowPlaying: @escaping () -> Void
    ) -> some View {
        WatchHomePages(page: $page) {
            WatchTodayScreen(
                isVisible: visibleScreen == .today,
                nowPlaying: nowPlaying,
                onOpenNowPlaying: onOpenNowPlaying,
                onOpenDay: { open(.day($0)) },
                onOpenReader: { open(.reader(WatchReadingRoute(day: $0, rowIndex: nil))) },
                onOpenListening: { open(.listening(WatchReadingRoute(day: $0, rowIndex: nil))) },
                onDayComplete: showCompleted
            )
        } episodes: {
            WatchEpisodesScreen(
                nowPlaying: nowPlaying,
                onOpenNowPlaying: onOpenNowPlaying,
                onOpenList: { open(.episodeList) },
                onOpenPlayer: { open(.episode($0)) }
            )
        }
    }

    /// None in the background: the system also starts the app there, to sync, with nobody looking.
    private var visibleScreen: WatchScreen? {
        if scenePhase == .background { return nil }
        if completedDay != nil { return .dayComplete }
        switch routes.last {
        case .day: return .day
        case .reader: return .reader
        case .listening: return .listening
        case .episodeList: return .episodeList
        case .episode: return .episodePlayer
        case .chapter: return .chapter
        case .bibleVersion: return .bibleVersion
        case nil: return page == .today ? .today : .episodes
        }
    }

    @ViewBuilder private func destination(of route: Route) -> some View {
        switch route {
        case let .day(day):
            WatchDayScreen(
                day: day,
                onOpenReader: { open(.reader($0)) },
                onOpenVersions: { open(.bibleVersion) },
                onDayComplete: showCompleted,
                onClose: { close(route) }
            )
        case let .reader(reader):
            WatchReaderScreen(
                route: reader,
                onOpenNext: { next in
                    guard let index = routes.firstIndex(of: route) else { return }
                    routes[index] = .reader(next)
                },
                onOpenListening: { open(.listening($0)) },
                onOpenVersions: { open(.bibleVersion) },
                onDayComplete: showCompleted,
                onClose: { close(route) }
            )
        case let .listening(listening):
            WatchListeningScreen(route: listening, onDayComplete: showCompleted, onClose: { close(route) })
        case .episodeList: WatchEpisodeListScreen(onOpenPlayer: { open(.episode($0)) })
        case let .episode(episode):
            WatchEpisodePlayerScreen(
                route: episode,
                isVisible: routes.last == route,
                onOpenChapter: { open(.chapter($0)) },
                onClose: { close(route) }
            )
        case let .chapter(chapter): WatchChapterScreen(route: chapter)
        case .bibleVersion: WatchBibleVersionScreen(onClose: { close(route) })
        }
    }

    /// A second quick tap would open the same screen twice, and leaving it would take two swipes.
    private func open(_ route: Route) {
        guard !routes.contains(route) else { return }
        routes.append(route)
    }

    /// Not in the background, where the audio may go on for an hour and the home never leaves the stack.
    private func followNowPlaying(_ isFollowing: Bool) {
        let model = nowPlayingModel ?? WatchPresenterModel(
            createHolder: { try WatchScreens.shared.createNowPlaying() },
            onAction: openPlayer
        )
        nowPlayingModel = model
        model.followState(isFollowing)
        model.followActions(isFollowing)
    }

    private func openPlayer(_ action: any WatchNowPlayingUiAction) {
        guard let action = action as? WatchNowPlayingUiActionOpenPlayer else { return }
        switch action.nowPlaying {
        case let chapter as WatchNowPlayingModelListening:
            open(.listening(WatchReadingRoute(day: chapter.day, rowIndex: chapter.rowIndex.map { Int($0.intValue) })))
        case let episode as WatchNowPlayingModelEpisode:
            open(
                .episode(
                    WatchEpisodeRoute(
                        bookId: episode.bookId,
                        episodeNumber: Int(episode.episodeNumber),
                        shouldResume: false
                    )
                )
            )
        default: break
        }
    }

    private func close(_ route: Route) {
        routes.removeAll { $0 == route }
    }

    private func showCompleted(_ day: PlanDayLocationModel) {
        completedDay = CompletedDay(day: day)
    }
}
