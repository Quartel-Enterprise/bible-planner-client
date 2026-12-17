import Observation
import Shared
import SwiftUI

/// Which mini player the card draws: its ViewModels let at most one of them show at a time.
enum RootMiniPlayerKind {
    case chapter
    case episode
}

/// Keeps the root's mini player ViewModels (the chapter's and the episode's) for the app's lifetime, follows their
/// state, and tells the root whether the card shows and how tall it is, as the background study card does.
@Observable
final class ListeningMiniPlayerOverlayModel {
    private(set) var player: ListeningPlayerUiModel?
    /// The last chapter that played, so the card keeps its content while it slides away after listening stops.
    private(set) var shownPlayer: ListeningPlayerUiModel?
    private(set) var episodePlayer: EpisodeMiniPlayerUiModel?
    /// The last episode that played, kept while the card slides away as `shownPlayer` is.
    private(set) var shownEpisodePlayer: EpisodeMiniPlayerUiModel?
    /// The one that showed last, so the card keeps drawing it while it slides away.
    private(set) var shownKind: RootMiniPlayerKind = .chapter
    /// Where the episode's video rests: a corner, or docked at a side as a small tab. The root lays it out there.
    private(set) var episodePlacement: EpisodeMiniPlayerPlacement?
    /// Runs when the episode's video moves to another place, so the root lays it out there.
    @ObservationIgnored var onEpisodePlacementChange: (() -> Void)?
    /// Set as the watch page's stage flies onto the video, which then shows in place rather than slide up again.
    @ObservationIgnored private var isLanding = false

    @ObservationIgnored private let host: NativeOverlayCardHost
    @ObservationIgnored private let connection: ViewModelConnection<ListeningMiniPlayerViewModel>
    @ObservationIgnored private let episodeConnection: ViewModelConnection<EpisodeMiniPlayerViewModel>
    @ObservationIgnored private var reportedHeight: CGFloat?
    @ObservationIgnored private var reportedVisibility: Bool?
    /// Whether the root shows the chapter in the tab bar's accessory, so the card stays away. The ViewModel hides the
    /// player itself while a reader, which draws its own, shows.
    private(set) var isSuppressed = false

    init(host: NativeOverlayCardHost) {
        self.host = host
        connection = ViewModelConnection { try NativeViewModels.shared.createListeningMiniPlayer() }
        episodeConnection = ViewModelConnection { try NativeViewModels.shared.createEpisodeMiniPlayer() }
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.receive(state) },
                viewModel.actionWatcher.observe { [weak self] action in self?.handle(action) },
            ]
        }
        episodeConnection.watch { viewModel in
            [viewModel.stateWatcher.observe { [weak self] state in self?.receive(state) }]
        }
    }

    var isVisible: Bool {
        player != nil || episodePlayer != nil
    }

    /// Only a chapter goes in the tab bar's accessory: an episode's video floats over the tabs as on any other page.
    var isChapterVisible: Bool {
        player != nil
    }

    var isCardVisible: Bool {
        isVisible && !isSuppressed
    }

    /// Whether the card shows the episode docked at a side, as its small tab.
    var isEpisodeDocked: Bool {
        shownKind == .episode && episodePlacement?.isDocked == true
    }

    func landNextEntrance() {
        isLanding = true
    }

    func cancelLanding() {
        isLanding = false
    }

    func consumeLanding() -> Bool {
        defer { isLanding = false }
        return isLanding
    }

    func setSuppressed(_ isSuppressed: Bool) {
        if self.isSuppressed != isSuppressed {
            self.isSuppressed = isSuppressed
        }
    }

    func send(_ event: any ListeningMiniPlayerUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    func send(_ event: any EpisodeMiniPlayerUiEvent) {
        episodeConnection.viewModel?.onEvent(event: event)
    }

    /// The card's height in points while it shows or slides away, and zero once it is gone, so the root hosts its view
    /// only that long.
    func reportHeight(_ height: CGFloat) {
        guard height != reportedHeight else { return }
        reportedHeight = height
        host.onHeightChange(heightPoints: Double(height))
    }

    func clear() {
        connection.clear()
        episodeConnection.clear()
    }

    private func receive(_ state: ListeningMiniPlayerUiState) {
        player = state.player
        if let player = state.player {
            shownPlayer = player
            shownKind = .chapter
        } else if episodePlayer != nil {
            shownKind = .episode
        }
        reportVisibility()
    }

    private func receive(_ state: EpisodeMiniPlayerUiState) {
        // The state comes ten times a second; only a new place is set, so the card isn't drawn again for nothing.
        if state.placement != episodePlacement {
            episodePlacement = state.placement
            onEpisodePlacementChange?()
        }
        episodePlayer = state.player
        if let player = state.player {
            shownEpisodePlayer = player
            shownKind = .episode
        } else if player != nil {
            shownKind = .chapter
        }
        reportVisibility()
    }

    private func reportVisibility() {
        // The state changes on every tick of playback; the root only lays out again when the card comes or goes.
        guard isVisible != reportedVisibility else { return }
        guard !isVisible else {
            report(isVisible: true)
            return
        }
        // When the audio changes hands, one ViewModel drops its player just before the other shows its own: the card
        // is only reported gone once the main queue has delivered both.
        DispatchQueue.main.async { [weak self] in
            guard let self, !self.isVisible else { return }
            self.report(isVisible: false)
        }
    }

    private func report(isVisible: Bool) {
        guard isVisible != reportedVisibility else { return }
        reportedVisibility = isVisible
        host.onVisibilityChange(isVisible: isVisible)
    }

    private func handle(_ action: any ListeningMiniPlayerUiAction) {
        guard action is ListeningMiniPlayerUiActionShowSleepTimerEnded else { return }
        let strings = ListeningText(localization: NativeLocalization.current(), bookNames: [:])
        NativeSnackbar.shared.show(text: strings.text("sleep_timer_ended"), isDismissible: true)
    }
}

/// Hosts the mini player over the root's pages; it lives as long as the root.
final class SwiftUIListeningMiniPlayerScreen: NativeScreen {
    let viewController: PlatformViewController
    /// Also the tab bar's accessory's, which shows the same chapter over the tabs on iOS 26.1 and later.
    let model: ListeningMiniPlayerOverlayModel

    init(host: NativeOverlayCardHost) {
        let model = ListeningMiniPlayerOverlayModel(host: host)
        self.model = model
        let hostingController = PlatformHostingController(rootView: ListeningMiniPlayerOverlayView(model: model))
        // The screen below shows around the card's rounded corners; an AppKit hosting view is clear already.
        #if os(iOS)
        hostingController.view.backgroundColor = .clear
        #endif
        // The root places the view above the tab bar or the screen's edge, so the card keeps no safe area of its own.
        hostingController.safeAreaRegions = []
        viewController = hostingController
    }

    func setSuppressed(_ isSuppressed: Bool) {
        model.setSuppressed(isSuppressed)
    }

    func dispose() {
        model.clear()
    }
}

/// The chapter playing, over every page but a reader's, which shows its own, as the reader's card; or the episode
/// playing, over every page but its player, as a small video at the window's trailing end. Either slides up when
/// listening starts and away once it stops.
struct ListeningMiniPlayerOverlayView: View {
    /// The room under the card, which the root's minimize of the watch page counts too.
    static let bottomPadding: CGFloat = 8

    let model: ListeningMiniPlayerOverlayModel
    @State private var localization = NativeLocalization.current()
    @State private var bookNames: [String: String] = [:]

    var body: some View {
        RootOverlayCard(
            isVisible: model.isCardVisible,
            // Listening started again, or the reader left, meanwhile keeps the card.
            isStillVisible: { model.isCardVisible },
            reportHeight: model.reportHeight,
            isEntranceSkipped: model.consumeLanding
        ) {
            RootMiniPlayerContent(model: model, localization: localization, bookNames: bookNames, isAccessory: false)
                .padding(.bottom, Self.bottomPadding)
        }
        .environment(\.locale, localization.locale)
        // Keyed by the language, so the book names follow an in-app language change.
        .task(id: localization.languageTag) {
            // Runs on the main actor, which Kotlin suspend functions called from Swift require.
            if let names = try? await NativeBookNames.shared.load() {
                bookNames = names
            }
        }
        .followingAppLanguage($localization)
    }
}

#if os(iOS)
/// Over the tabs on iOS 26.1 and later, the chapter's mini player is the tab bar's bottom accessory, as in the system's
/// own players: the tab bar places it and keeps the tabs' content above it. Earlier versions, every other page and an
/// episode's video get the root's card.
struct ListeningMiniPlayerTabAccessory: ViewModifier {
    let model: ListeningMiniPlayerOverlayModel?
    @State private var localization = NativeLocalization.current()
    @State private var bookNames: [String: String] = [:]

    static var isSupported: Bool {
        if #available(iOS 26.1, *) {
            return true
        }
        return false
    }

    func body(content: Content) -> some View {
        if #available(iOS 26.1, *), let model {
            content
                .tabViewBottomAccessory(isEnabled: model.isChapterVisible) {
                    RootMiniPlayerContent(
                        model: model,
                        localization: localization,
                        bookNames: bookNames,
                        isAccessory: true
                    )
                    .environment(\.locale, localization.locale)
                }
                // Keyed by the language, so the book names follow an in-app language change.
                .task(id: localization.languageTag) {
                    // Runs on the main actor, which Kotlin suspend functions called from Swift require.
                    if let names = try? await NativeBookNames.shared.load() {
                        bookNames = names
                    }
                }
        } else {
            content
        }
    }
}
#endif

/// Whichever mini player shows, as the card over the pages or the row of the tab bar's accessory, which only ever
/// holds a chapter: while the audio changes hands it may still be on as the episode's player arrives.
private struct RootMiniPlayerContent: View {
    let model: ListeningMiniPlayerOverlayModel
    let localization: NativeLocalization
    let bookNames: [String: String]
    let isAccessory: Bool

    var body: some View {
        if !isAccessory, model.isEpisodeDocked, let placement = model.episodePlacement {
            EpisodeMiniDockTab(
                corner: placement.corner,
                strings: EpisodePlayerText(localization: localization),
                onTap: { model.send(EpisodeMiniPlayerUiEventOnDockedTabClick.shared) }
            )
        } else if !isAccessory, model.shownKind == .episode, let episode = model.shownEpisodePlayer {
            EpisodeMiniPlayer(
                player: episode,
                strings: EpisodePlayerText(localization: localization),
                onEvent: model.send
            )
        } else if let chapter = model.shownPlayer {
            let player = ListeningMiniPlayer(
                player: chapter,
                strings: ListeningText(localization: localization, bookNames: bookNames),
                onEvent: model.send
            )
            if isAccessory {
                player.accessory
            } else {
                player
            }
        }
    }
}
