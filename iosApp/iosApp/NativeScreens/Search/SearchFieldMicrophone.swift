#if os(iOS)
import SwiftUI
import UIKit

extension View {
    /// Puts the voice search's microphone at the end of the screen's system search field while `isShown`, where
    /// the device recognizes speech in the app language. `searchable` takes no button of its own, so this reaches
    /// the search bar it creates.
    func searchFieldMicrophone(isShown: Bool, strings: SearchText, action: @escaping () -> Void) -> some View {
        background {
            SearchFieldMicrophoneInstaller(
                isShown: isShown && VoiceSearchRecognizer.isAvailable(languageTag: strings.localization.appLanguageTag),
                label: strings.text("voice_search"),
                action: action
            )
            .frame(width: 0, height: 0)
            .accessibilityHidden(true)
        }
    }
}

private struct SearchFieldMicrophoneInstaller: UIViewControllerRepresentable {
    let isShown: Bool
    let label: String
    let action: () -> Void

    func makeUIViewController(context _: Context) -> SearchFieldMicrophoneController {
        SearchFieldMicrophoneController()
    }

    func updateUIViewController(_ controller: SearchFieldMicrophoneController, context _: Context) {
        controller.isShown = isShown
        controller.label = label
        controller.action = action
        controller.apply()
    }
}

private final class SearchFieldMicrophoneController: UIViewController {
    /// The search controller reaches the navigation item after this view does, so the first tries find no field:
    /// it keeps looking for two seconds.
    private let maxAttempts = 20
    private let retryDelay: TimeInterval = 0.1

    var isShown = false
    var label = ""
    var action: () -> Void = {}
    private var attempts = 0
    /// One retry at a time: each update that finds no field would otherwise start a chain of its own, and they
    /// share the attempts.
    private var isRetryPending = false

    private lazy var button: UIButton = {
        var configuration = UIButton.Configuration.plain()
        configuration.image = UIImage(systemName: "mic")
        configuration.preferredSymbolConfigurationForImage = UIImage.SymbolConfiguration(textStyle: .body)
        configuration.contentInsets = NSDirectionalEdgeInsets(top: 6, leading: 8, bottom: 6, trailing: 8)
        let button = UIButton(
            configuration: configuration,
            primaryAction: UIAction { [weak self] _ in self?.action() }
        )
        button.tintColor = .secondaryLabel
        button.isPointerInteractionEnabled = true
        return button
    }()

    /// The field holding the button, so hiding it needs no search, and leaving takes it out while no parent leads there.
    private weak var installedField: UISearchTextField?

    override func willMove(toParent parent: UIViewController?) {
        // Why: once this leaves, its button would stay in the field, dead, since its action reaches this controller.
        if parent == nil { removeButton() }
        super.willMove(toParent: parent)
    }

    override func didMove(toParent parent: UIViewController?) {
        super.didMove(toParent: parent)
        apply()
    }

    override func viewDidAppear(_ animated: Bool) {
        super.viewDidAppear(animated)
        attempts = 0
        apply()
    }

    func apply() {
        button.accessibilityLabel = label
        guard isShown else {
            removeButton()
            return
        }
        guard let field = searchField else {
            retry()
            return
        }
        if field.rightView !== button { field.rightView = button }
        field.rightViewMode = .always
        installedField = field
    }

    private func removeButton() {
        if let installedField, installedField.rightView === button {
            installedField.rightView = nil
            installedField.rightViewMode = .never
        }
        installedField = nil
    }

    private func retry() {
        guard parent != nil, !isRetryPending, attempts < maxAttempts else { return }
        attempts += 1
        isRetryPending = true
        DispatchQueue.main.asyncAfter(deadline: .now() + retryDelay) { [weak self] in
            self?.isRetryPending = false
            self?.apply()
        }
    }

    private var searchField: UISearchTextField? {
        var controller = parent
        while let current = controller {
            if let searchController = current.navigationItem.searchController {
                return searchController.searchBar.searchTextField
            }
            controller = current.parent
        }
        return nil
    }
}
#endif
