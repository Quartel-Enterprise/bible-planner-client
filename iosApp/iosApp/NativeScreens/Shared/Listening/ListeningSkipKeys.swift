import Shared
import SwiftUI

extension View {
    /// The keys that skip in the chapter that plays (`ListeningSkipKey`), on the Mac and on an iPad or iPhone with a
    /// keyboard. A text or a control that uses them keeps them. `isEmbedded` is the pane beside the reader.
    @ViewBuilder
    func listeningSkipKeys(
        canSkip: Bool,
        isEmbedded: Bool,
        onSkip: @escaping (_ seconds: Int, _ isRepeat: Bool) -> Void
    ) -> some View {
        #if os(macOS)
        background(ListeningSkipKeys(canSkip: canSkip, onSkip: onSkip))
        #else
        modifier(ListeningSkipKeysModifier(canSkip: canSkip, isEmbedded: isEmbedded, onSkip: onSkip))
        #endif
    }
}

#if os(macOS)
private struct ListeningSkipKeys: View {
    let canSkip: Bool
    let onSkip: (Int, Bool) -> Void

    var body: some View {
        WindowKeyMonitor(scope: .window, onKey: handle)
            .accessibilityHidden(true)
    }

    /// Whether the key was the player's, which the window then doesn't see.
    private func handle(_ event: NSEvent) -> Bool {
        guard canSkip, let window = event.window, window.attachedSheet == nil,
              event.modifierFlags.isDisjoint(with: [.command, .control, .option, .shift])
        else { return false }
        let name: String? = switch event.specialKey {
        case .leftArrow: "left"
        case .rightArrow: "right"
        default: event.charactersIgnoringModifiers?.lowercased()
        }
        guard let skipKey = ListeningSkipKey.entries.first(where: { $0.key == name }),
              event.specialKey == nil || !usesArrows(window.firstResponder)
        else { return false }
        onSkip(Int(skipKey.seconds), event.isARepeat)
        return true
    }

    /// A control moves with the arrows, but for the lists, the player's own and the sidebar, which one of the two has the
    /// focus most of the time and only go up and down, and the position slider, whose arrows are the player's skip.
    private func usesArrows(_ responder: NSResponder?) -> Bool {
        responder is NSControl && !(responder is NSTableView) && !(responder is NSSlider)
    }
}
#else
private struct ListeningSkipKeysModifier: ViewModifier {
    let canSkip: Bool
    let isEmbedded: Bool
    let onSkip: (Int, Bool) -> Void

    @State private var latest = LatestSkip()
    @FocusState private var isFocused: Bool

    func body(content: Content) -> some View {
        latest.canSkip = canSkip
        latest.onSkip = onSkip
        return content
            .holdsPlayerKeys(isEnabled: true, isKept: !isEmbedded, isFocused: $isFocused)
            .modifier(ListeningSkipKeyListener(latest: latest))
    }
}

/// What a key does as of the player's last update.
private final class LatestSkip {
    var canSkip = false
    var onSkip: ((Int, Bool) -> Void)?

    func handle(_ press: KeyPress) -> KeyPress.Result {
        guard canSkip, press.modifiers.isDisjoint(with: [.command, .control, .option, .shift]),
              let skipKey = ListeningSkipKey.entries.first(where: { $0.matches(press) })
        else { return .ignored }
        onSkip?(Int(skipKey.seconds), press.phase == .repeat)
        return .handled
    }
}

/// Why: `onKeyPress` keeps its closure in the environment, and one that is new on every playback tick rebuilds the open
/// sleep timer menu. `latest` is the same object on every tick, so this is never built again.
private struct ListeningSkipKeyListener: ViewModifier {
    let latest: LatestSkip

    func body(content: Content) -> some View {
        content.onKeyPress(phases: [.down, .repeat]) { press in latest.handle(press) }
    }
}

private extension ListeningSkipKey {
    /// By the letter typed in lower case, so Caps Lock doesn't matter.
    func matches(_ press: KeyPress) -> Bool {
        switch key {
        case "left": press.key == .leftArrow
        case "right": press.key == .rightArrow
        default: press.characters.lowercased() == key
        }
    }
}
#endif
