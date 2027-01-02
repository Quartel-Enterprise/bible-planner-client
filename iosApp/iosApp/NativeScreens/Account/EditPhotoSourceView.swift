import Observation
import PhotosUI
import Shared
import SwiftUI
#if os(iOS)
import UIKit
#else
import AppKit
#endif
import UniformTypeIdentifiers

/// What differs between the two screens over the profile photo ViewModel, passed in as the shared entries pass their
/// navigation callbacks: the photo source sheet replaces itself with the crop screen, closes once the photo changes
/// and leaves its closing messages to the root, and the expanded photo pushes the crop screen, stays open after a
/// change and shows every message in itself.
struct PhotoScreenStrategy {
    /// The screen's own route, which its close pops only while it is on top.
    let route: any NavRoute
    /// Opens the crop screen the ViewModel asks for; `exit` leaves this screen's route at most once.
    let openCrop: (_ action: ProfilePhotoUiActionOpenCrop, _ exit: RouteExit) -> Void
    let onPhotoChanged: (_ exit: RouteExit) -> Void
    /// Shows a message that outlives the screen, given the screen's own controller; nil shows it in the screen.
    let showClosingMessage: ((_ text: String, _ screen: PlatformViewController?) -> Void)?

    static let photoSource = PhotoScreenStrategy(
        route: EditPhotoSourceNavRoute.shared,
        openCrop: { action, exit in
            exit.leave { NativeNavigator.shared.navigateReplacingTop(route: action.route) }
        },
        onPhotoChanged: { exit in
            exit.leave { NativeNavigator.shared.navigateBack() }
        },
        showClosingMessage: { text, screen in
            AccountMessage.show(text, isDismissible: true, besides: screen)
        }
    )

    /// The crop screen goes over the expanded photo, which comes back once it closes; the root's snackbar would sit
    /// under the expanded photo, so it shows its messages itself.
    static let expandedPhoto = PhotoScreenStrategy(
        route: ExpandedPhotoNavRoute.shared,
        openCrop: { action, _ in NativeNavigator.shared.navigate(route: action.route) },
        onPhotoChanged: { _ in },
        showClosingMessage: nil
    )
}

/// Keeps the profile photo ViewModel for the screen's lifetime, follows its state and actions, and opens the system
/// photo picker or the camera when it asks; `PhotoScreenStrategy` holds what the photo source sheet and the expanded
/// photo do differently.
@Observable
final class EditPhotoSourceScreenModel {
    private(set) var state: ProfilePhotoUiState? = nil
    var message: EditProfileMessageKind? = nil
    var isPhotoPickerShown = false
    var isCameraShown = false
    /// A picker is up or still sliding away: UIKit drops an alert presented over it, so a message waits for it.
    @ObservationIgnored private var isPickerOnScreen = false
    @ObservationIgnored private var pendingMessage: EditProfileMessageKind? = nil
    /// The dialog's or sheet's own controller, which a message sent as it closes doesn't count as covering the root.
    /// Asked for when needed: a Mac sheet that comes back has a new one.
    @ObservationIgnored var screenController: () -> PlatformViewController? = { nil }
    @ObservationIgnored private let routeExit = RouteExit()
    @ObservationIgnored private let strategy: PhotoScreenStrategy

    @ObservationIgnored private let connection = ViewModelConnection<ProfilePhotoViewModel> {
        try NativeViewModels.shared.createProfilePhoto()
    }

    /// The expanded photo while its route is on the back stack, which the crop screen it opens hands its message to.
    /// Set by the screen that builds it, and cleared when it goes away.
    static weak var openExpandedPhoto: EditPhotoSourceScreenModel?

    init(strategy: PhotoScreenStrategy) {
        self.strategy = strategy
        connection.watch { viewModel in
            [
                viewModel.stateWatcher.observe { [weak self] state in self?.state = state },
                viewModel.actionWatcher.observe { [weak self] action in self?.handle(action) },
            ]
        }
    }

    var profile: UserProfile? {
        state.flatMap { NativeLoadable.shared.valueOrNull(loadable: $0.profile) as? UserProfile }
    }

    /// The ViewModel offers the camera on every phone; a device without one (the simulator, a Mac) hides it.
    var isCameraOffered: Bool {
        #if os(iOS)
        (state?.isCameraAvailable ?? false) && UIImagePickerController.isSourceTypeAvailable(.camera)
        #else
        false
        #endif
    }

    /// Whether the message's alert shows; the alert's own dismissal clears it.
    var isMessageShown: Bool {
        get { message != nil }
        set { if !newValue { message = nil } }
    }

    func send(_ event: ProfilePhotoUiEvent) {
        connection.viewModel?.onEvent(event: event)
    }

    /// The shared sheet closes itself, without telling its ViewModel.
    func close() {
        routeExit.leave(from: strategy.route)
    }

    /// Hands the picked image to the ViewModel as a file, which opens the shared crop screen.
    func receiveLibraryPhoto(_ provider: NSItemProvider?) {
        isPhotoPickerShown = false
        guard let provider else { return }
        provider.loadDataRepresentation(forTypeIdentifier: UTType.image.identifier) { [weak self] data, _ in
            let url = data.flatMap(PickedPhotoFile.write(data:))
            DispatchQueue.main.async { self?.sendPicked(url) }
        }
    }

    #if os(iOS)
    func receiveCameraPhoto(_ image: UIImage?) {
        isCameraShown = false
        guard let image else { return }
        DispatchQueue.global(qos: .userInitiated).async { [weak self] in
            let url = PickedPhotoFile.write(image: image)
            DispatchQueue.main.async { self?.sendPicked(url) }
        }
    }
    #endif

    /// A picker finished sliding away: the message that came while it moved can show now.
    func pickerDidDismiss() {
        isPickerOnScreen = false
        if let pendingMessage {
            message = pendingMessage
            self.pendingMessage = nil
        }
    }

    func clear() {
        if Self.openExpandedPhoto === self {
            Self.openExpandedPhoto = nil
        }
        connection.clear()
    }

    /// A message from the crop screen this one opened, shown once this screen is back on top.
    func showReturned(_ message: EditProfileMessageKind) {
        show(message)
    }

    private func sendPicked(_ url: URL?) {
        send(ProfilePhotoUiEventOnImagePicked(file: url.map { NativePhotoPicker.shared.createPickedFile(url: $0) }))
    }

    private func handle(_ action: any ProfilePhotoUiAction) {
        if let openCrop = action as? ProfilePhotoUiActionOpenCrop {
            strategy.openCrop(openCrop, routeExit)
        } else if action is ProfilePhotoUiActionPhotoChanged {
            strategy.onPhotoChanged(routeExit)
        } else if action is ProfilePhotoUiActionLaunchGalleryPicker {
            isPickerOnScreen = true
            isPhotoPickerShown = true
        } else if action is ProfilePhotoUiActionLaunchCameraPicker {
            isPickerOnScreen = true
            isCameraShown = true
        } else if let snackbar = action as? ProfilePhotoUiActionShowSnackbar {
            show(EditProfileMessageKind(snackbar.message))
        }
    }

    private func show(_ message: EditProfileMessageKind?) {
        guard let message else { return }
        if message.isShownAfterClosing, let showClosingMessage = strategy.showClosingMessage {
            let strings = AccountText(localization: NativeLocalization.current())
            showClosingMessage(strings.editProfileMessage(message), screenController())
        } else if isPickerOnScreen {
            pendingMessage = message
        } else {
            self.message = message
        }
    }
}

/// The profile photo sheet: the account provider's photo, the photo library, the camera, or removing the photo.
struct EditPhotoSourceView: View {
    @Bindable var model: EditPhotoSourceScreenModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = AccountText(localization: localization)
        SheetNavigation(
            title: strings.text("edit_profile_photo_title"),
            closeTitle: strings.text("close"),
            onClose: model.close
        ) {
            List {
                if let profile = model.profile, profile.hasProviderPhoto, !profile.isUsingProviderPhoto {
                    sourceButton(strings.text("edit_profile_photo_use_provider"), systemImage: "person.crop.circle") {
                        model.send(ProfilePhotoUiEventOnUseProviderPhotoClick.shared)
                    }
                }
                sourceButton(strings.text("edit_profile_photo_gallery"), systemImage: "photo.on.rectangle") {
                    model.send(ProfilePhotoUiEventOnPickFromGalleryClick.shared)
                }
                if model.isCameraOffered {
                    sourceButton(strings.text("edit_profile_photo_camera"), systemImage: "camera") {
                        model.send(ProfilePhotoUiEventOnTakePhotoClick.shared)
                    }
                }
                if model.profile?.hasVisiblePhoto == true {
                    Button(role: .destructive) {
                        model.send(ProfilePhotoUiEventOnRemovePhotoClick.shared)
                    } label: {
                        Label(strings.text("edit_profile_photo_remove"), systemImage: "trash")
                    }
                }
            }
        }
        .profilePhotoPickers(model: model, strings: strings, localization: $localization)
    }

    private func sourceButton(_ title: String, systemImage: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Label(title, systemImage: systemImage)
                .frame(maxWidth: .infinity, alignment: .leading)
                .contentShape(Rectangle())
        }
        .choiceRowButtonStyle()
    }
}

extension View {
    /// The photo library, the camera and the message alert the profile photo screens open from their model, in the
    /// in-app language they follow.
    func profilePhotoPickers(
        model: EditPhotoSourceScreenModel,
        strings: AccountText,
        localization: Binding<NativeLocalization>
    ) -> some View {
        modifier(ProfilePhotoPickers(model: model, strings: strings, localization: localization))
    }
}

private struct ProfilePhotoPickers: ViewModifier {
    @Bindable var model: EditPhotoSourceScreenModel
    let strings: AccountText
    @Binding var localization: NativeLocalization

    func body(content: Content) -> some View {
        content
            .sheet(isPresented: $model.isPhotoPickerShown, onDismiss: model.pickerDidDismiss) {
                PhotoLibraryPicker(onFinish: model.receiveLibraryPhoto)
                    .ignoresSafeArea()
            }
            #if os(iOS)
            .fullScreenCover(isPresented: $model.isCameraShown, onDismiss: model.pickerDidDismiss) {
                CameraPicker(onFinish: model.receiveCameraPhoto)
                    .ignoresSafeArea()
            }
            #endif
            // Waits for the screen to be on screen: a message from the crop screen arrives as it slides back in.
            .dialogAlert(model.message.map(strings.editProfileMessage) ?? "", isPresented: $model.isMessageShown) {
                Button(strings.text("ok"), role: .cancel) {}
            } message: {
                EmptyView()
            }
            .environment(\.locale, localization.locale)
            .followingAppLanguage($localization)
    }
}

#if os(iOS)
/// The system camera, front-facing like the shared screen's, returning the photo or nil when cancelled.
struct CameraPicker: UIViewControllerRepresentable {
    let onFinish: (UIImage?) -> Void

    func makeUIViewController(context: Context) -> UIImagePickerController {
        let picker = UIImagePickerController()
        picker.sourceType = .camera
        if UIImagePickerController.isCameraDeviceAvailable(.front) {
            picker.cameraDevice = .front
        }
        picker.delegate = context.coordinator
        return picker
    }

    func updateUIViewController(_ uiViewController: UIImagePickerController, context: Context) {}

    func makeCoordinator() -> Coordinator {
        Coordinator(onFinish: onFinish)
    }

    final class Coordinator: NSObject, UIImagePickerControllerDelegate, UINavigationControllerDelegate {
        private let onFinish: (UIImage?) -> Void

        init(onFinish: @escaping (UIImage?) -> Void) {
            self.onFinish = onFinish
        }

        func imagePickerController(
            _ picker: UIImagePickerController,
            didFinishPickingMediaWithInfo info: [UIImagePickerController.InfoKey: Any]
        ) {
            onFinish(info[.originalImage] as? UIImage)
        }

        func imagePickerControllerDidCancel(_ picker: UIImagePickerController) {
            onFinish(nil)
        }
    }
}

#endif
