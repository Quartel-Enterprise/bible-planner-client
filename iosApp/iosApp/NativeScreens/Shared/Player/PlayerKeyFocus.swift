import SwiftUI

extension View {
    /// Takes the keyboard's focus for a player's keys, which `onKeyPress` needs, as it comes on screen and, on iOS while
    /// `isKept`, whenever nothing else has it. A control focused inside it answers its own keys first. A player beside
    /// another page doesn't keep it: a text being typed in there isn't the focus system's, and would lose its keyboard.
    func holdsPlayerKeys(isEnabled: Bool, isKept: Bool, isFocused: FocusState<Bool>.Binding) -> some View {
        modifier(PlayerKeyFocusModifier(isEnabled: isEnabled, isKept: isKept, isFocused: isFocused))
    }
}

private struct PlayerKeyFocusModifier: ViewModifier {
    let isEnabled: Bool
    let isKept: Bool
    let isFocused: FocusState<Bool>.Binding
    #if os(iOS)
    @State private var place = PlayerPlace()
    #endif

    func body(content: Content) -> some View {
        content
            .focusable(isEnabled)
            .focusEffectDisabled()
            .focused(isFocused)
            // Why: the page appears before it is reported shown and while it loads, when it can't take focus yet, and
            // it takes it back when a sheet or a page over it leaves.
            .onChange(of: isEnabled, initial: true) { _, canFocus in
                if canFocus { isFocused.wrappedValue = true }
            }
            #if os(iOS)
            .background(PlayerPlaceReader(place: place))
            // The Mac reads the window's key events. Here a key needs the focus, so the page takes it back once nothing
            // has it: a touch cleared it, or the button that had it left with the controls.
            .onReceive(NotificationCenter.default.publisher(for: UIFocusSystem.didUpdateNotification)) { _ in
                takeFocusBack()
            }
            .onChange(of: isFocused.wrappedValue) { _, hasFocus in
                if !hasFocus { takeFocusBack() }
            }
            #endif
    }

    #if os(iOS)
    private func takeFocusBack() {
        let isFocusElsewhere = UIApplication.shared.connectedScenes
            .compactMap { ($0 as? UIWindowScene)?.focusSystem?.focusedItem }
            .contains { _ in true }
        if isEnabled, isKept, !place.isCovered, !isFocused.wrappedValue, !isFocusElsewhere { isFocused.wrappedValue = true }
    }
    #endif
}

#if os(iOS)
/// Where the player is, to leave the focus to a sheet presented over it, which may have nothing focused itself.
private final class PlayerPlace {
    weak var view: UIView?

    var isCovered: Bool {
        guard let view, var top = view.window?.rootViewController else { return false }
        while let presented = top.presentedViewController, !presented.isBeingDismissed { top = presented }
        return !view.isDescendant(of: top.view)
    }
}

private struct PlayerPlaceReader: UIViewRepresentable {
    let place: PlayerPlace

    func makeUIView(context: Context) -> UIView {
        let view = UIView()
        view.isUserInteractionEnabled = false
        place.view = view
        return view
    }

    func updateUIView(_ view: UIView, context: Context) {}
}
#endif
