import SwiftUI
import WatchShared

extension View {
    /// Covers the screen with what came of asking the iPhone to go somewhere, while `result` has something to say.
    func openOnIphoneResult(_ result: Binding<WatchOpenOnIphoneResult?>) -> some View {
        fullScreenCover(item: result) { result in
            WatchOpenOnIphoneResultView(result: result)
        }
    }
}

struct WatchOpenOnIphoneResult: Identifiable {
    let result: OpenOnPhoneResult
    /// The key of what waits for the person on the iPhone.
    let note: String

    var id: OpenOnPhoneResult { result }
    var isOpened: Bool { result == .opened }
}

/// watchOS brings nothing to the front of the iPhone, so the person is asked to open the app there.
private struct WatchOpenOnIphoneResultView: View {
    let result: WatchOpenOnIphoneResult

    var body: some View {
        WatchCenteredPage {
            Image(systemName: result.isOpened ? "iphone" : "iphone.slash")
                .font(.title2)
                .foregroundStyle(result.isOpened ? AnyShapeStyle(.tint) : AnyShapeStyle(.secondary))
                .frame(width: 52, height: 52)
                .background(.quaternary, in: .circle)
                .padding(.bottom, 8)
                .accessibilityHidden(true)
            Text(WatchText.text(title))
                .font(.headline)
            if let note {
                Text(WatchText.text(note))
                    .font(.footnote)
                    .foregroundStyle(.secondary)
            }
        }
    }

    private var title: String {
        switch result.result {
        case .opened: "open_on_iphone"
        case .appMissing: "iphone_app_missing"
        case .phoneOutOfReach: "iphone_far"
        default: "connect_failed_title"
        }
    }

    private var note: String? {
        switch result.result {
        case .opened: result.note
        case .appMissing: nil
        case .phoneOutOfReach: WatchIphoneReach.note
        default: "connect_failed_note"
        }
    }
}
