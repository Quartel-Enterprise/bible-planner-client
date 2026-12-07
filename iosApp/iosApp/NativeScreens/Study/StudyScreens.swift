import Observation
import Shared
import SwiftUI
#if os(iOS)
import UIKit
#endif

/// The chapter study's ViewModel needs nothing beyond its state and events; the host sends its width.
typealias ChapterStudyScreenModel =
    NativeScreenModel<ChapterStudyViewModel, ChapterStudyUiState, any ChapterStudyUiEvent>

/// Builds the chapter study and the day study, each with the model that keeps its ViewModel.
enum StudyScreens {
    static func chapterStudy(route: ChapterStudyNavRoute, isWide: Bool) -> any NativeWideLayoutScreen {
        let model = ChapterStudyScreenModel(
            { try NativeViewModels.shared.createChapterStudy(route: route) },
            deliver: { viewModel, event in viewModel.onEvent(event: event) }
        )
        model.followState { viewModel, onEach in viewModel.stateWatcher.observe(onEach: onEach) }
        // Beside a wide reader the study shares its pane with the listening player.
        let pane = StudyPaneWidth(isWide: isWide)
        return SwiftUIStudyScreen(
            rootView: ReaderSidePanelView(pane: pane, isCompanion: route.isCompanion) { ChapterStudyView(model: model, pane: pane) },
            isWide: isWide,
            onWideLayoutChange: { isWide in
                pane.isWide = isWide
                model.send(ChapterStudyUiEventOnWidthClassChanged(isWide: isWide))
            },
            onDispose: model.clear
        )
    }

    static func dayStudy(route: DayStudyNavRoute) -> any NativeScreen {
        SwiftUIDayStudyScreen(model: DayStudyScreenModel(route: route))
    }
}

/// Whether the chapter study sits beside the reader, where it drops its bar for a header of its own. The shared state
/// doesn't carry it, so the screen keeps it here.
@Observable
final class StudyPaneWidth {
    var isWide: Bool

    init(isWide: Bool) {
        self.isWide = isWide
    }
}

/// Hosts a SwiftUI study in place of its shared entry; Compose disposes it when the entry leaves the back stack.
final class SwiftUIStudyScreen: NativeWideLayoutScreen {
    let viewController: PlatformViewController
    private let bar: StudyBarVisibility
    private let onWideLayout: (Bool) -> Void
    private let onDispose: () -> Void

    /// `isWide` is the root's width as the screen is built, so a study beside the other pane never shows its bar.
    init(
        rootView: some View,
        isWide: Bool,
        onWideLayoutChange: @escaping (Bool) -> Void,
        onDispose: @escaping () -> Void
    ) {
        bar = StudyBarVisibility(isHidden: isWide)
        viewController = makePageController(rootView: rootView.environment(bar), bridgesToWindow: false)
        Self.setBarHidden(isWide, of: viewController)
        onWideLayout = onWideLayoutChange
        self.onDispose = onDispose
    }

    /// Beside the reader, what the study explains is already in sight and back leaves both panes, so the
    /// bar goes away.
    func onWideLayoutChange(isWide: Bool) {
        Self.setBarHidden(isWide, of: viewController)
        bar.isHidden = isWide
        onWideLayout(isWide)
    }

    /// The Mac's study has no bar of its own to hide: `StudyBarVisibility` drops its header instead.
    private static func setBarHidden(_ isHidden: Bool, of controller: PlatformViewController) {
        #if os(iOS)
        (controller as? UINavigationController)?.setNavigationBarHidden(isHidden, animated: false)
        #endif
    }

    func dispose() {
        onDispose()
    }
}

/// The day study, always a page of its own, so it keeps its back button and title at any width.
final class SwiftUIDayStudyScreen: NativeScreen {
    let viewController: PlatformViewController
    private let model: DayStudyScreenModel

    init(model: DayStudyScreenModel) {
        self.model = model
        viewController = makePageController(
            rootView: DayStudyView(model: model).environment(StudyBarVisibility(isHidden: false)),
            bridgesToWindow: false
        )
    }

    func dispose() {
        model.clear()
    }
}

/// Whether the study shows its back button and title, which it doesn't beside the reader. On the Mac the
/// study never feeds the window's toolbar (`makePageController`'s `bridgesToWindow`), so it draws them in a header.
@Observable
final class StudyBarVisibility {
    var isHidden: Bool

    init(isHidden: Bool) {
        self.isHidden = isHidden
    }
}
