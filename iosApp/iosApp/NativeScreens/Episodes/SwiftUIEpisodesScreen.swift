import Observation
import Shared
import SwiftUI

/// Keeps the Episodes ViewModel for the tab's lifetime and follows its state and actions.
@Observable
final class EpisodesScreenModel {
    private(set) var state: (any EpisodesUiState)? = nil
    /// Set when the ViewModel is about to replace the search text itself (a tapped suggestion, a spoken search), so
    /// the field takes its next query; typing clears it, so a late state never overwrites what was typed since.
    @ObservationIgnored var takesNextQuery = false

    @ObservationIgnored private var voiceRecognizer: VoiceSearchRecognizer?

    @ObservationIgnored private let connection = ViewModelConnection<EpisodesViewModel> {
        try NativeViewModels.shared.createEpisodes()
    }

    init() {
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.state = state },
                viewModel.actionWatcher.observe { [weak self] action in self?.handle(action) },
            ]
        }
    }

    func send(_ event: any EpisodesUiEvent) {
        if event is EpisodesUiEventOnSearchSuggestionClick || isSpokenQuery(event) {
            takesNextQuery = true
        }
        connection.viewModel?.onEvent(event: event)
    }

    /// A result the ViewModel turns into the search: one with words, while the sheet still listens. A blank or late
    /// one changes no query, so it must not leave the field waiting for one.
    private func isSpokenQuery(_ event: any EpisodesUiEvent) -> Bool {
        guard let result = event as? EpisodesUiEventOnVoiceSearchResult,
              !result.transcript.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty,
              let loaded = state as? EpisodesUiStateLoaded else { return false }
        return loaded.voiceSearch is BookVoiceSearchStateListening
    }

    /// Ends the tab: stops watching and clears the ViewModel, which cancels its work.
    func clear() {
        MainActor.assumeIsolated { voiceRecognizer?.stop() }
        connection.clear()
    }

    private func handle(_ action: any EpisodesUiAction) {
        switch action {
        case is EpisodesUiActionShowPlaybackFailure:
            EpisodesNotice.showPlaybackFailure()
        case let start as EpisodesUiActionStartVoiceRecognition:
            // The watchers deliver on the main thread, where the recognizer lives.
            MainActor.assumeIsolated {
                let recognizer = voiceRecognizer ?? VoiceSearchRecognizer()
                voiceRecognizer = recognizer
                recognizer.start(
                    languageTag: start.languageTag,
                    microphoneId: start.microphoneId
                ) { [weak self] report in
                    self?.send(report.episodesEvent)
                }
            }
        case is EpisodesUiActionStopVoiceRecognition:
            MainActor.assumeIsolated { voiceRecognizer?.stop() }
        case is EpisodesUiActionOpenMicrophoneSettings:
            MainActor.assumeIsolated { VoiceSearchRecognizer.openMicrophoneSettings() }
        default:
            break
        }
    }
}

extension VoiceSearchSheetAction {
    /// The Episodes tab's event for what the person did in the voice search sheet.
    var episodesEvent: any EpisodesUiEvent {
        switch self {
        case .cancel: EpisodesUiEventOnVoiceSearchCancel.shared
        case .retry: EpisodesUiEventOnVoiceSearchRetry.shared
        case .openSettings: EpisodesUiEventOnMicrophoneSettingsClick.shared
        case .dismissDenied: EpisodesUiEventOnMicrophoneDeniedDismiss.shared
        case let .selectMicrophone(id): EpisodesUiEventOnMicrophoneSelect(microphoneId: id)
        }
    }
}

extension VoiceSearchReport {
    /// The Episodes tab's event for what a voice search heard.
    var episodesEvent: any EpisodesUiEvent {
        switch self {
        case let .transcript(transcript): EpisodesUiEventOnVoiceSearchTranscript(transcript: transcript)
        case let .result(transcript): EpisodesUiEventOnVoiceSearchResult(transcript: transcript)
        case let .failure(failure): EpisodesUiEventOnVoiceSearchFailure(failure: failure)
        case let .microphonesAvailable(microphones, defaultMicrophoneId):
            EpisodesUiEventOnMicrophonesAvailable(microphones: microphones, defaultMicrophoneId: defaultMicrophoneId)
        case .pickedMicrophoneUnavailable: EpisodesUiEventOnPickedMicrophoneUnavailable.shared
        }
    }
}

/// The notices every episodes surface shows on the root's snackbar, as Android does.
enum EpisodesNotice {
    static func showPlaybackFailure() {
        let strings = EpisodesText(localization: NativeLocalization.current())
        NativeSnackbar.shared.show(text: strings.text("playback_failed"), isDismissible: true)
    }

    /// Within this long of the last one, a download failure is the same one again.
    private static let sameFailureWindow: TimeInterval = 2
    /// The player and the series under it both hear a download fail; only the first one tells the person.
    nonisolated(unsafe) private static var lastDownloadFailure: Date?

    /// An alert instead while the downloads sheet is open, since the root's snackbar would sit under it.
    static func showDownloadFailure(isNoStorage: Bool) {
        let now = Date()
        if let last = lastDownloadFailure, now.timeIntervalSince(last) < sameFailureWindow { return }
        lastDownloadFailure = now
        let strings = EpisodesText(localization: NativeLocalization.current())
        NativeMessage.show(
            strings.downloadFailure(isNoStorage: isNoStorage),
            isDismissible: true,
            buttonTitle: strings.text("ok"),
            besides: nil
        )
    }
}

/// Builds the SwiftUI Episodes tab; the root disposes it when the tab goes away for good.
enum EpisodesScreens {
    static func episodes() -> any NativeScreen {
        let model = EpisodesScreenModel()
        return SwiftUITabScreen(rootView: EpisodesView(model: model), usesLargeTitle: false, onDispose: model.clear)
    }

    static func series(route: EpisodeSeriesNavRoute) -> any NativeScreen {
        SwiftUIEpisodeSeriesScreen(route: route)
    }

    static func player(route: EpisodePlayerNavRoute) -> any NativeScreen {
        SwiftUIEpisodePlayerScreen(route: route)
    }
}
