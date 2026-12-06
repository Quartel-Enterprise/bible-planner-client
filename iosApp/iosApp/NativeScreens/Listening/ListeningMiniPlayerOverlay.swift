import Observation
import Shared
import SwiftUI

/// Keeps the root's mini player ViewModel for the app's lifetime, follows its state, and tells the root whether the
/// card shows and how tall it is, as the background study card does.
@Observable
final class ListeningMiniPlayerOverlayModel {
    private(set) var player: ListeningPlayerUiModel?
    /// The last chapter that played, so the card keeps its content while it slides away after listening stops.
    private(set) var shownPlayer: ListeningPlayerUiModel?

    @ObservationIgnored private let host: NativeOverlayCardHost
    @ObservationIgnored private let connection: ViewModelConnection<ListeningMiniPlayerViewModel>
    @ObservationIgnored private var reportedHeight: CGFloat?
    @ObservationIgnored private var reportedVisibility: Bool?
    /// Whether a reader is in the stack, which tells the end of the sleep timer itself.
    @ObservationIgnored var isReaderShown = false
    /// Whether the root shows the chapter elsewhere (a reader on top, the tab bar's accessory), so the card stays away.
    private(set) var isSuppressed = false

    init(host: NativeOverlayCardHost) {
        self.host = host
        connection = ViewModelConnection { try NativeViewModels.shared.createListeningMiniPlayer() }
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.receive(state) },
                viewModel.actionWatcher.observe { [weak self] action in self?.handle(action) },
            ]
        }
    }

    var isVisible: Bool {
        player != nil
    }

    var isCardVisible: Bool {
        isVisible && !isSuppressed
    }

    func setSuppressed(_ isSuppressed: Bool) {
        if self.isSuppressed != isSuppressed {
            self.isSuppressed = isSuppressed
        }
    }

    func send(_ event: any ListeningMiniPlayerUiEvent) {
        connection.viewModel?.onEvent(event: event)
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
    }

    private func receive(_ state: ListeningMiniPlayerUiState) {
        player = state.player
        if let player = state.player {
            shownPlayer = player
        }
        // The state changes on every tick of playback; the root only lays out again when the card comes or goes.
        let isVisible = state.player != nil
        guard isVisible != reportedVisibility else { return }
        reportedVisibility = isVisible
        host.onVisibilityChange(isVisible: isVisible)
    }

    private func handle(_ action: any ListeningMiniPlayerUiAction) {
        guard action is ListeningMiniPlayerUiActionShowSleepTimerEnded, !isReaderShown else { return }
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

    func setReaderShown(_ isShown: Bool) {
        model.isReaderShown = isShown
    }

    func setSuppressed(_ isSuppressed: Bool) {
        model.setSuppressed(isSuppressed)
    }

    func dispose() {
        model.clear()
    }
}

/// The chapter playing, over every page but a reader's, which shows its own: the same card as the reader's, sliding
/// up when listening starts and away once it stops.
struct ListeningMiniPlayerOverlayView: View {
    let model: ListeningMiniPlayerOverlayModel
    @State private var localization = NativeLocalization.current()
    @State private var bookNames: [String: String] = [:]

    var body: some View {
        let strings = ListeningText(localization: localization, bookNames: bookNames)
        RootOverlayCard(
            isVisible: model.isCardVisible,
            // Listening started again, or the reader closed, meanwhile keeps the card.
            isStillVisible: { model.isCardVisible },
            reportHeight: model.reportHeight
        ) {
            if let player = model.shownPlayer {
                ListeningMiniPlayer(player: player, strings: strings, onEvent: model.send)
                    .padding(.bottom, 8)
            }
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
/// Over the tabs on iOS 26.1 and later, the mini player is the tab bar's bottom accessory, as in the system's own
/// players: the tab bar places it, tucks it in beside the bar when the bar minimizes, and keeps the tabs' content above
/// it. Earlier versions, and every other page, get the root's card.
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
                .tabViewBottomAccessory(isEnabled: model.isVisible) {
                    if let player = model.shownPlayer {
                        ListeningMiniPlayer(
                            player: player,
                            strings: ListeningText(localization: localization, bookNames: bookNames),
                            onEvent: model.send
                        )
                        .accessory
                        .environment(\.locale, localization.locale)
                    }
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
