import SwiftUI

/// A page of the home with its main button always at the bottom of the screen, under text that scrolls when it is long.
struct WatchButtonPage<Content: View>: View {
    enum Emphasis {
        case primary
        case secondary
    }

    let buttonText: String
    let emphasis: Emphasis
    let onButtonClick: () -> Void
    @ViewBuilder let content: Content

    @Environment(\.colorSchemeContrast) private var contrast

    var body: some View {
        WatchTextPage { content }
            .safeAreaInset(edge: .bottom) {
                button.buttonBorderShape(.capsule)
            }
    }

    @ViewBuilder private var button: some View {
        switch emphasis {
        case .primary:
            Button(action: onButtonClick) {
                // The accent color is lighter with the system's increased contrast, too light for white text.
                label.foregroundStyle(contrast == .increased ? .black : .white)
            }
            .buttonStyle(.borderedProminent)
        case .secondary:
            Button(action: onButtonClick) {
                label.foregroundStyle(.tint)
            }
            .buttonStyle(.bordered)
        }
    }

    private var label: some View {
        Text(buttonText)
            .fontWeight(.semibold)
            .frame(maxWidth: .infinity)
    }
}

/// A page of the home with text alone, from the leading edge.
struct WatchTextPage<Content: View>: View {
    @ViewBuilder let content: Content

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 1) {
                content
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.horizontal, 6)
        }
        .scrollBounceBehavior(.basedOnSize)
    }
}
