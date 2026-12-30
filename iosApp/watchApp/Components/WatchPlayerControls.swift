import SwiftUI
import WatchKit

/// The system's volume, which the crown changes while the control has the focus.
struct WatchVolumeControl: WKInterfaceObjectRepresentable {
    /// Each new value takes the crown back. SwiftUI draws the control once, before it is on the screen, so the focus
    /// can't be asked for there.
    let focusRequests: Int

    final class Coordinator {
        var lastFocusRequest = 0
    }

    func makeCoordinator() -> Coordinator {
        Coordinator()
    }

    func makeWKInterfaceObject(context _: Context) -> WKInterfaceVolumeControl {
        WKInterfaceVolumeControl(origin: .local)
    }

    func updateWKInterfaceObject(_ control: WKInterfaceVolumeControl, context: Context) {
        guard focusRequests != context.coordinator.lastFocusRequest else { return }
        context.coordinator.lastFocusRequest = focusRequests
        control.focus()
    }
}

/// The volume control as a small icon. The system draws it 40 points wide whatever its frame, and the edge of the screen
/// would cut that.
struct WatchVolumeIndicator: View {
    let focusRequests: Int

    var body: some View {
        WatchVolumeControl(focusRequests: focusRequests)
            .scaleEffect(0.5)
            .frame(width: 20, height: 20)
    }
}

/// Gives the crown to the volume when the player appears, when the app comes back, and after a scroll with the finger,
/// which hands it to the scrolled view.
private struct WatchVolumeCrown: ViewModifier {
    @Binding var focusRequests: Int
    @Environment(\.scenePhase) private var scenePhase

    func body(content: Content) -> some View {
        content
            .onScrollEnd { focusRequests += 1 }
            .onAppear {
                // In the next turn, once the control is on the screen.
                Task { @MainActor in focusRequests += 1 }
            }
            .onChange(of: scenePhase) { _, phase in
                if phase == .active { focusRequests += 1 }
            }
    }
}

/// An option whose tap moves to its next value: a list of them wouldn't fit under the finger.
struct WatchValueButton: View {
    let text: String
    let value: String
    let onClick: () -> Void

    var body: some View {
        Button(action: onClick) {
            // The name of an episode or of the headphones may not fit beside the text, and goes under it.
            ViewThatFits(in: .horizontal) {
                HStack {
                    Text(text)
                    Spacer(minLength: 8)
                    valueText
                }
                VStack(alignment: .leading, spacing: 0) {
                    Text(text)
                    valueText
                        .font(.footnote)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .buttonBorderShape(.roundedRectangle)
    }

    private var valueText: some View {
        Text(value)
            .lineLimit(1)
            .foregroundStyle(.secondary)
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
    /// For the scrolled view of a player with a `WatchVolumeControl`.
    func watchVolumeCrown(focusRequests: Binding<Int>) -> some View {
        modifier(WatchVolumeCrown(focusRequests: focusRequests))
    }

    /// watchOS 10 doesn't tell when a scroll ends, so there the crown keeps scrolling until the player opens again.
    @ViewBuilder func onScrollEnd(_ action: @escaping () -> Void) -> some View {
        if #available(watchOS 11, *) {
            onScrollPhaseChange { _, phase in
                if phase == .idle { action() }
            }
        } else {
            self
        }
    }

    /// The double tap of the fingers, on the systems that let an app choose what it does.
    @ViewBuilder func watchPrimaryGesture() -> some View {
        if #available(watchOS 11, *) {
            handGestureShortcut(.primaryAction)
        } else {
            self
        }
    }
}
