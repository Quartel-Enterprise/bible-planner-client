import UIKit
import SwiftUI

struct ContentView: View {
    let nativeScreenFactory: SwiftUINativeScreenFactory

    var body: some View {
        NativeRootView(nativeScreenFactory: nativeScreenFactory)
            .ignoresSafeArea()
            .background(WindowAccentTint())
    }
}

/// Gives the app's window the accent color as its tint. Every screen is a hosting controller UIKit presents in that
/// window, and takes its tint, so SwiftUI's own `tint` on the root wouldn't reach them; the window's default tint is
/// the system's blue, whatever the target's global accent color names.
private struct WindowAccentTint: UIViewRepresentable {
    func makeUIView(context: Context) -> UIView {
        WindowTintView()
    }

    func updateUIView(_ uiView: UIView, context: Context) {}

    private final class WindowTintView: UIView {
        override func didMoveToWindow() {
            super.didMoveToWindow()
            window?.tintColor = UIColor(resource: .accent)
        }
    }
}
