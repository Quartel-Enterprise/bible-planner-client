import SwiftUI

/// The other action of a page, beside or over its main button. The system's own sizes jump from too low to touch to as tall
/// as the main one, which leaves no room for both.
struct WatchSmallButton<Label: View>: View {
    let onClick: () -> Void
    @ViewBuilder let label: Label

    var body: some View {
        Button(action: onClick) {
            label
                .lineLimit(1)
                .minimumScaleFactor(0.6)
                .padding(.vertical, 4)
        }
        .buttonStyle(.bordered)
        .buttonBorderShape(.capsule)
        .controlSize(.mini)
    }
}

extension WatchSmallButton where Label == Text {
    init(text: String, onClick: @escaping () -> Void) {
        self.init(onClick: onClick) { Text(text) }
    }
}
