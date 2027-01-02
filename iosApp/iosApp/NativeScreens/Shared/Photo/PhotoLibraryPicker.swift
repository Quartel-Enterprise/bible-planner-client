import PhotosUI
import SwiftUI
#if os(iOS)
import UIKit
#else
import AppKit
#endif

// The system photo picker for one image, returning its item provider or nil when cancelled.
#if os(iOS)
struct PhotoLibraryPicker: UIViewControllerRepresentable {
    let onFinish: (NSItemProvider?) -> Void

    func makeUIViewController(context: Context) -> PHPickerViewController {
        PhotoLibraryPickerCoordinator.makePicker(delegate: context.coordinator)
    }

    func updateUIViewController(_ uiViewController: PHPickerViewController, context: Context) {}

    func makeCoordinator() -> PhotoLibraryPickerCoordinator {
        PhotoLibraryPickerCoordinator(onFinish: onFinish)
    }
}
#else
struct PhotoLibraryPicker: NSViewControllerRepresentable {
    let onFinish: (NSItemProvider?) -> Void

    func makeNSViewController(context: Context) -> PHPickerViewController {
        PhotoLibraryPickerCoordinator.makePicker(delegate: context.coordinator)
    }

    func updateNSViewController(_ nsViewController: PHPickerViewController, context: Context) {}

    func makeCoordinator() -> PhotoLibraryPickerCoordinator {
        PhotoLibraryPickerCoordinator(onFinish: onFinish)
    }
}
#endif

final class PhotoLibraryPickerCoordinator: NSObject, PHPickerViewControllerDelegate {
    private let onFinish: (NSItemProvider?) -> Void

    init(onFinish: @escaping (NSItemProvider?) -> Void) {
        self.onFinish = onFinish
    }

    static func makePicker(delegate: PhotoLibraryPickerCoordinator) -> PHPickerViewController {
        var configuration = PHPickerConfiguration()
        configuration.filter = .images
        configuration.selectionLimit = 1
        let picker = PHPickerViewController(configuration: configuration)
        picker.delegate = delegate
        return picker
    }

    func picker(_ picker: PHPickerViewController, didFinishPicking results: [PHPickerResult]) {
        onFinish(results.first?.itemProvider)
    }
}
