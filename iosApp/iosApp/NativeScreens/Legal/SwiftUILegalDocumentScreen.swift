import Observation
import Shared
import SwiftUI

/// Maps the legal texts' screen to text in the in-app language; the texts themselves come from the site.
struct LegalStrings: Equatable, LocalizedStringTable {
    static let table = "Legal"

    let localization: NativeLocalization

    func title(_ page: LegalPage) -> String {
        page == .termsOfService ? text("terms_of_service") : text("privacy_policy")
    }

    /// The day the text last changed, long ("December 18, 2026") in the in-app language's own format.
    func lastUpdated(_ day: LegalDate) -> String {
        let components = DateComponents(year: Int(day.year), month: Int(day.month), day: Int(day.day))
        guard let date = Calendar(identifier: .gregorian).date(from: components) else { return "" }
        return format("last_updated", date.formatted(.dateTime.day().month(.wide).year().locale(locale)))
    }
}

/// One request to scroll the text to a section's block, or to its top.
struct LegalSectionScroll: Equatable {
    let id = UUID()
    let blockIndex: Int?
}

/// Keeps the ViewModel of a legal text for the screen's lifetime, follows its state, scrolls to the sections its links
/// name and opens the addresses that leave the app.
@Observable
final class LegalDocumentScreenModel {
    let page: LegalPage
    private(set) var state: LegalDocumentUiState?
    private(set) var sectionScroll: LegalSectionScroll?
    /// Whether the text already opened at the section a link asked for, so coming back to it stays put.
    @ObservationIgnored var didFocus = false

    @ObservationIgnored private let connection: ViewModelConnection<LegalDocumentViewModel>

    init(route: LegalDocumentNavRoute) {
        page = route.page
        connection = ViewModelConnection {
            try NativeViewModels.shared.createLegalDocument(route: route)
        }
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.state = state },
                viewModel.actionWatcher.observe { [weak self] action in self?.handle(action) },
            ]
        }
    }

    func send(_ event: any LegalDocumentUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    func clear() {
        connection.clear()
    }

    private func handle(_ action: any LegalDocumentUiAction) {
        switch action {
        case let scroll as LegalDocumentUiActionScrollToSection:
            sectionScroll = LegalSectionScroll(blockIndex: scroll.blockIndex?.intValue)
        case let openUrl as LegalDocumentUiActionOpenUrl:
            guard let url = URL(string: openUrl.url) else { return }
            PlatformActions.open(url)
        default:
            break
        }
    }
}

/// Hosts a legal text as a page; the root disposes it when the entry leaves the back stack.
final class SwiftUILegalDocumentScreen: NativeScreen {
    let viewController: PlatformViewController
    private let model: LegalDocumentScreenModel

    init(route: LegalDocumentNavRoute) {
        let model = LegalDocumentScreenModel(route: route)
        self.model = model
        viewController = makePageController(rootView: LegalDocumentView(model: model))
    }

    func dispose() {
        model.clear()
    }
}
