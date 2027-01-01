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
                isShown: isShown,
                languageTag: strings.localization.appLanguageTag,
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
    let languageTag: String
    let label: String
    let action: () -> Void

    func makeUIViewController(context _: Context) -> SearchFieldMicrophoneController {
        SearchFieldMicrophoneController()
    }

    func updateUIViewController(_ controller: SearchFieldMicrophoneController, context _: Context) {
        controller.isShown = isShown
        controller.languageTag = languageTag
        controller.label = label
        controller.action = action
        controller.apply()
    }
}

private final class SearchFieldMicrophoneController: UIViewController {
    var isShown = false
    var label = ""
    var action: () -> Void = {}
    var languageTag = "" {
        didSet {
            if languageTag != oldValue { refreshAvailability() }
        }
    }

    /// Asked once per language and each time the screen appears, not on every update: an unavailable answer
    /// builds a recognizer on the main thread, and it can change while the app runs.
    private var isRecognitionAvailable = false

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
    /// The search controller reaches a navigation item after this view does: these tell when, instead of a timer.
    private var searchControllerObservations: [NSKeyValueObservation] = []

    override func willMove(toParent parent: UIViewController?) {
        // Why: once this leaves, its button would stay in the field, dead, since its action reaches this controller.
        if parent == nil {
            removeButton()
            searchControllerObservations = []
        }
        super.willMove(toParent: parent)
    }

    override func didMove(toParent parent: UIViewController?) {
        super.didMove(toParent: parent)
        apply()
    }

    override func viewDidAppear(_ animated: Bool) {
        super.viewDidAppear(animated)
        refreshAvailability()
        apply()
    }

    func apply() {
        button.accessibilityLabel = label
        guard isShown, isRecognitionAvailable else {
            removeButton()
            return
        }
        guard let field = searchField else {
            observeSearchControllers()
            return
        }
        searchControllerObservations = []
        if field.rightView !== button { field.rightView = button }
        field.rightViewMode = .always
        if installedField !== field {
            installedField = field
            // The search bar is free to set its field's right view as editing starts or ends: put the button back.
            field.addTarget(self, action: #selector(fieldEditingChanged), for: [.editingDidBegin, .editingDidEnd])
        }
    }

    @objc private func fieldEditingChanged() {
        apply()
    }

    private func refreshAvailability() {
        isRecognitionAvailable = VoiceSearchRecognizer.isAvailable(languageTag: languageTag)
    }

    private func removeButton() {
        if let installedField {
            installedField.removeTarget(self, action: #selector(fieldEditingChanged), for: .allEditingEvents)
            if installedField.rightView === button {
                installedField.rightView = nil
                installedField.rightViewMode = .never
            }
        }
        installedField = nil
    }

    private func observeSearchControllers() {
        searchControllerObservations = ancestors.map { ancestor in
            ancestor.navigationItem.observe(\.searchController) { [weak self] _, _ in
                // Next turn of the main queue: the search bar isn't set up inside the change itself.
                DispatchQueue.main.async { self?.apply() }
            }
        }
    }

    private var ancestors: [UIViewController] {
        Array(sequence(first: parent) { $0?.parent }.compactMap { $0 })
    }

    private var searchField: UISearchTextField? {
        ancestors.lazy.compactMap(\.navigationItem.searchController).first?.searchBar.searchTextField
    }
}
#endif
