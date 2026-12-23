import SwiftUI

extension View {
    /// Covers the screen with what came of asking the iPhone to go somewhere, while `result` has something to say.
    func openOnIphoneResult(_ result: Binding<WatchOpenOnIphoneResult?>) -> some View {
        fullScreenCover(item: result) { result in
            WatchOpenOnIphoneResultView(result: result)
        }
    }
}

struct WatchOpenOnIphoneResult: Identifiable {
    let isOpened: Bool
    /// The key of what waits for the person on the iPhone.
    let note: String

    var id: Bool { isOpened }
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
            Text(WatchText.text(result.isOpened ? "open_on_iphone" : "iphone_far"))
                .font(.headline)
            if result.isOpened {
                Text(WatchText.text(result.note))
                    .font(.footnote)
                    .foregroundStyle(.secondary)
            }
        }
    }
}
