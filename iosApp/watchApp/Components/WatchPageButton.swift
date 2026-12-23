import SwiftUI

/// A button as wide as the screen. Only one on a screen is primary.
struct WatchPageButton: View {
    enum Emphasis {
        case primary
        case secondary
    }

    let text: String
    let emphasis: Emphasis
    var lineLimit = 1
    let onClick: () -> Void

    @Environment(\.colorSchemeContrast) private var contrast

    var body: some View {
        Button(action: onClick) {
            Text(text)
                .fontWeight(.semibold)
                .lineLimit(lineLimit)
                .minimumScaleFactor(0.7)
                .foregroundStyle(textStyle)
        }
        .buttonStyle(WatchPageButtonStyle(background: background))
    }

    private var textStyle: AnyShapeStyle {
        switch emphasis {
        // The accent color is lighter with the system's increased contrast, too light for white text.
        case .primary: AnyShapeStyle(contrast == .increased ? .black : .white)
        case .secondary: AnyShapeStyle(.tint)
        }
    }

    private var background: AnyShapeStyle {
        switch emphasis {
        case .primary: AnyShapeStyle(.tint)
        // Not translucent: a long text scrolls under the button.
        case .secondary: AnyShapeStyle(Color(white: 0.17))
        }
    }
}

/// The system's bordered styles are taller, and leave no room on the page for its other actions.
private struct WatchPageButtonStyle: ButtonStyle {
    let background: AnyShapeStyle

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .padding(.horizontal, 12)
            .padding(.vertical, 4)
            .frame(maxWidth: .infinity, minHeight: 44)
            .background(background, in: .capsule)
            .opacity(configuration.isPressed ? 0.7 : 1)
            .contentShape(.capsule)
    }
}
