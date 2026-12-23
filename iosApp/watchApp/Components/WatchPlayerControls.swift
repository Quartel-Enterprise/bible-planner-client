import SwiftUI
import WatchKit

/// The system's volume, which takes the crown while the player is on screen.
struct WatchVolumeControl: WKInterfaceObjectRepresentable {
    func makeWKInterfaceObject(context _: Context) -> WKInterfaceVolumeControl {
        WKInterfaceVolumeControl(origin: .local)
    }

    func updateWKInterfaceObject(_ control: WKInterfaceVolumeControl, context _: Context) {
        control.focus()
    }
}

/// An option whose tap moves to its next value: a list of them wouldn't fit under the finger.
struct WatchValueButton: View {
    let text: String
    let value: String
    let onClick: () -> Void

    var body: some View {
        Button(action: onClick) {
            HStack {
                Text(text)
                    .frame(maxWidth: .infinity, alignment: .leading)
                Text(value)
                    .foregroundStyle(.secondary)
            }
        }
        .buttonBorderShape(.roundedRectangle)
    }
}

struct WatchToggleRow: View {
    let text: String
    let isOn: Bool
    let onToggle: (Bool) -> Void

    var body: some View {
        Toggle(text, isOn: Binding(get: { isOn }, set: onToggle))
            .toggleStyle(.switch)
            .padding(.horizontal, 12)
            .padding(.vertical, 8)
            .background(.quinary, in: .rect(cornerRadius: 16))
    }
}

extension View {
    /// The double tap of the fingers, on the systems that let an app choose what it does.
    @ViewBuilder func watchPrimaryGesture() -> some View {
        if #available(watchOS 11, *) {
            handGestureShortcut(.primaryAction)
        } else {
            self
        }
    }
}
