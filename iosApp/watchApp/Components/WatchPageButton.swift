import SwiftUI

/// A button as wide as the screen. Only one on a screen is primary.
struct WatchPageButton: View {
    enum Emphasis {
        case primary
        case secondary
    }

    let text: String
    let emphasis: Emphasis
    let onClick: () -> Void

    @Environment(\.colorSchemeContrast) private var contrast

    var body: some View {
        button.buttonBorderShape(.capsule)
    }

    @ViewBuilder private var button: some View {
        switch emphasis {
        case .primary:
            Button(action: onClick) {
                // The accent color is lighter with the system's increased contrast, too light for white text.
                label.foregroundStyle(contrast == .increased ? .black : .white)
            }
            .buttonStyle(.borderedProminent)
        case .secondary:
            Button(action: onClick) {
                label.foregroundStyle(.tint)
            }
            .buttonStyle(.bordered)
        }
    }

    private var label: some View {
        Text(text)
            .fontWeight(.semibold)
            .frame(maxWidth: .infinity)
    }
}
