import Shared
import SwiftUI

/// A key as the shared shortcuts name it (`EpisodePlayerShortcut.defaultKeys`): the character it types, in lower case
/// for a letter and with "shift+" before one typed with Shift, or its name when it types nothing ("space", "left").
struct EpisodePlayerKey: Hashable {
    private static let shiftPrefix = EpisodePlayerShortcut.companion.SHIFT_KEY_PREFIX
    private static let namedKeys: [String: KeyEquivalent] = [
        "space": .space,
        "left": .leftArrow,
        "right": .rightArrow,
        "up": .upArrow,
        "down": .downArrow,
        "home": .home,
        "end": .end,
    ]

    let name: String

    init(name: String) {
        self.name = name
    }

    /// The key pressed, or nil for one that is never the player's: a command of the system, or a key like Tab.
    init?(key: KeyEquivalent, characters: String, modifiers: EventModifiers) {
        guard modifiers.isDisjoint(with: [.command, .control]) else { return nil }
        let isShifted = modifiers.contains(.shift)
        if let named = Self.namedKeys.first(where: { $0.value == key })?.key {
            guard !modifiers.contains(.option) else { return nil }
            name = isShifted ? Self.shiftPrefix + named : named
            return
        }
        // By the character typed rather than the key's place, so "?" and "<" work on any keyboard.
        guard characters.count == 1, let character = characters.first,
              character.isLetter || character.isNumber || character.isPunctuation || character.isSymbol
        else { return nil }
        guard character.isLetter else {
            name = String(character)
            return
        }
        // Option types some keyboards' symbols, but turns a letter into another one ("ƒ"), which no key cap shows.
        guard !modifiers.contains(.option) else { return nil }
        name = (isShifted ? Self.shiftPrefix : "") + character.lowercased()
    }

    private var isShifted: Bool {
        name.hasPrefix(Self.shiftPrefix)
    }

    private var base: String {
        isShifted ? String(name.dropFirst(Self.shiftPrefix.count)) : name
    }

    /// Whether a focused control may use the key itself: Space presses a button, the arrows move in a list or a slider.
    var isUsedByControls: Bool {
        Self.namedKeys[base] != nil
    }

    /// The digit's value, for the ten keys that seek to a tenth of the episode.
    var digit: Int? {
        name.count == 1 ? Int(name) : nil
    }

    /// How the menu bar and the Command key's overlay know the key: as it is, since the system would turn "?" into the
    /// character in its place on another keyboard ("ç" on a Brazilian one).
    var keyboardShortcut: KeyboardShortcut? {
        guard let key = Self.namedKeys[base] ?? base.first.map({ KeyEquivalent($0) }) else { return nil }
        return KeyboardShortcut(key, modifiers: isShifted ? .shift : [], localization: .custom)
    }

    /// What each key cap of the list says, and what VoiceOver says for them.
    func caps(strings: EpisodePlayerText) -> (texts: [String], spoken: String) {
        let cap: String
        let spoken: String
        switch base {
        case "space": (cap, spoken) = (strings.text("key_space"), strings.text("key_space"))
        case "left": (cap, spoken) = ("←", strings.text("key_left"))
        case "right": (cap, spoken) = ("→", strings.text("key_right"))
        case "up": (cap, spoken) = ("↑", strings.text("key_up"))
        case "down": (cap, spoken) = ("↓", strings.text("key_down"))
        case "home": (cap, spoken) = ("Home", "Home")
        case "end": (cap, spoken) = ("End", "End")
        default: (cap, spoken) = (base.uppercased(), base.uppercased())
        }
        return isShifted ? (["Shift", cap], "Shift + \(spoken)") : ([cap], spoken)
    }
}

extension EpisodePlayerUiStateLoaded {
    /// The shortcuts that work here: theater mode belongs to a page with two columns, and full screen to an episode with
    /// a video.
    func supportedShortcuts(hasTheaterMode: Bool, hasFullScreen: Bool) -> [EpisodePlayerShortcutUiModel] {
        shortcuts.filter { item in
            switch item.shortcut {
            case .theaterMode: hasTheaterMode
            case .fullScreen: hasFullScreen
            default: true
            }
        }
    }
}

/// The player on screen, for the app's menu: which shortcuts it can do now, with their keys, and what does them. Empty while no player is
/// on top, or one of its sheets is open, which greys the menu out.
@Observable
final class EpisodePlayerCommandTarget {
    static let shared = EpisodePlayerCommandTarget()

    private(set) var shortcuts: [EpisodePlayerShortcutUiModel] = []
    @ObservationIgnored private var onPress: ((EpisodePlayerShortcut, Bool) -> Void)?
    /// The player the target belongs to, so one that leaves late doesn't take it from the next.
    @ObservationIgnored private var owner: UUID?
    #if os(iOS)
    /// Above a held key's pace, and below that of a key pressed again and again.
    private static let longestRepeatInterval: TimeInterval = 0.15
    @ObservationIgnored private var lastPress: (shortcut: EpisodePlayerShortcut, time: Date)?
    #endif

    func set(
        owner: UUID,
        shortcuts: [EpisodePlayerShortcutUiModel],
        onPress: @escaping (EpisodePlayerShortcut, Bool) -> Void
    ) {
        guard !shortcuts.isEmpty else {
            clear(owner: owner)
            return
        }
        self.owner = owner
        self.onPress = onPress
        if self.shortcuts != shortcuts { self.shortcuts = shortcuts }
    }

    func clear(owner: UUID) {
        guard self.owner == owner else { return }
        self.owner = nil
        onPress = nil
        if !shortcuts.isEmpty { shortcuts = [] }
    }

    func press(_ shortcut: EpisodePlayerShortcut) {
        #if os(macOS)
        let event = NSApplication.shared.currentEvent.flatMap { $0.type == .keyDown ? $0 : nil }
        // The menu takes a key before the focus does, so one a focused control uses itself goes on to the control, and
        // a text being typed in keeps every key: its letters, digits and symbols are the menu's too.
        if let event, let control = event.window?.firstResponder,
           control is NSText || (control is NSControl && EpisodePlayerKey(event: event)?.isUsedByControls == true) {
            control.keyDown(with: event)
            return
        }
        let isRepeat = event?.isARepeat == true
        #else
        // UIKit doesn't say which press a held key repeats, so a press right after the same one is taken as one.
        let now = Date()
        let isRepeat = lastPress.map { last in
            last.shortcut == shortcut && now.timeIntervalSince(last.time) < Self.longestRepeatInterval
        } ?? false
        lastPress = (shortcut, now)
        #endif
        onPress?(shortcut, isRepeat)
    }
}

/// The player's menu in the Mac's menu bar and the iPad's, whose keys the overlay of a held Command key lists too.
struct EpisodePlayerCommands: Commands {
    let localization: NativeLocalization

    var body: some Commands {
        let strings = EpisodePlayerText(localization: localization)
        CommandMenu(Text(verbatim: strings.text("menu"))) {
            ForEach(EpisodePlayerShortcutSection.all) { section in
                Section {
                    ForEach(section.shortcuts, id: \.name) { shortcut in
                        EpisodePlayerCommandButton(shortcut: shortcut, strings: strings)
                    }
                }
            }
        }
    }
}

private struct EpisodePlayerCommandButton: View {
    let shortcut: EpisodePlayerShortcut
    let strings: EpisodePlayerText

    private var target: EpisodePlayerCommandTarget {
        .shared
    }

    var body: some View {
        let item = target.shortcuts.first { $0.shortcut == shortcut }
        Button(strings.shortcut(shortcut)) { target.press(shortcut) }
            // Only while the player can use it: a disabled item keeps its key from the rest of the app all the same, and
            // the arrows would stop moving the cursor in every text field.
            .keyboardShortcut(item?.keys.first.flatMap { EpisodePlayerKey(name: $0).keyboardShortcut })
            .buttonRepeatBehavior(shortcut.isRepeatable ? .enabled : .disabled)
            .disabled(item == nil)
    }
}

/// The menu's groups: the shortcuts Apple's platforms can do, but the digits, which are ten keys for one line.
private struct EpisodePlayerShortcutSection: Identifiable {
    let id: String
    let shortcuts: [EpisodePlayerShortcut]

    static let all: [EpisodePlayerShortcutSection] = [
        EpisodePlayerShortcutSection(id: "transport", shortcuts: [
            .playPause, .skipBackwardShort, .skipForwardShort, .skipBackward, .skipForward, .seekToStart, .seekToEnd,
        ]),
        EpisodePlayerShortcutSection(id: "speed", shortcuts: [.slower, .faster]),
        EpisodePlayerShortcutSection(id: "episodes", shortcuts: [.previousEpisode, .nextEpisode]),
        EpisodePlayerShortcutSection(id: "picture", shortcuts: [
            .fullScreen, .theaterMode, .minimize, .subtitles, .transcript,
        ]),
        EpisodePlayerShortcutSection(id: "list", shortcuts: [.shortcutsList]),
    ]
}

/// What a menu's item and a key do, as of the page's last update: both keep the first closure they are given.
/// Why: it handles the keys itself, since a closure over the modifier, which holds this object, would never free the page.
private final class LatestPress {
    var shortcuts: [EpisodePlayerShortcutUiModel] = []
    var onPress: ((EpisodePlayerShortcut, _ isRepeat: Bool) -> Void)?
    var onPercentPress: ((Int) -> Void)?
    var onEscape: (() -> Bool)?

    func handle(_ press: KeyPress) -> KeyPress.Result {
        if press.key == .escape { return !shortcuts.isEmpty && onEscape?() == true ? .handled : .ignored }
        guard let key = EpisodePlayerKey(key: press.key, characters: press.characters, modifiers: press.modifiers)
        else { return .ignored }
        return handle(key, isRepeat: press.phase == .repeat) ? .handled : .ignored
    }

    func handle(_ key: EpisodePlayerKey, isRepeat: Bool) -> Bool {
        guard let shortcut = shortcuts.first(where: { $0.keys.contains(key.name) })?.shortcut else { return false }
        if shortcut == .seekToPercent {
            if let digit = key.digit, !isRepeat { onPercentPress?(digit * 10) }
        } else {
            onPress?(shortcut, isRepeat)
        }
        return true
    }
}

/// Why: `onKeyPress` keeps its closure in the environment, and one that is new on every playback tick rebuilds the
/// stage's open menu (`EpisodeStageMenu`). `latest` is the same object on every tick, so this is never built again.
private struct EpisodeKeyListener: ViewModifier {
    let latest: LatestPress

    func body(content: Content) -> some View {
        content.onKeyPress(phases: [.down, .repeat]) { press in latest.handle(press) }
    }
}

/// The player's keys, on the Mac and on an iPad or iPhone with a keyboard. The page takes the keyboard's focus for them,
/// and a control focused inside it (a capsule, a row, the segmented control) answers its own space and arrows first.
/// `shortcuts` is empty while the keys aren't the player's: under another page, or with a sheet open over it.
private struct EpisodePlayerKeysModifier: ViewModifier {
    let shortcuts: [EpisodePlayerShortcutUiModel]
    let onPress: (EpisodePlayerShortcut, _ isRepeat: Bool) -> Void
    let onPercentPress: (Int) -> Void
    /// Whether Escape has something to leave; without it the key goes on to whoever else wants it.
    let isEscapeEnabled: Bool
    /// Escape: whether there was a panel or the full screen to leave.
    let onEscape: () -> Bool

    @State private var owner = UUID()
    @State private var latest = LatestPress()
    @FocusState private var isFocused: Bool

    private var isEnabled: Bool {
        !shortcuts.isEmpty
    }

    func body(content: Content) -> some View {
        latest.shortcuts = shortcuts
        latest.onPress = onPress
        latest.onPercentPress = onPercentPress
        latest.onEscape = onEscape
        return content
            .focusable(isEnabled)
            .focusEffectDisabled()
            .focused($isFocused)
            // Why: the page appears before it is reported shown and while the episode loads, when it can't take
            // focus yet, and it takes it back when a sheet or a page over it leaves.
            .onChange(of: isEnabled, initial: true) { _, canFocus in
                if canFocus { isFocused = true }
            }
            #if os(iOS)
            .onEscapeKey(isEnabled: isEnabled && isEscapeEnabled) { _ = onEscape() }
            // The Mac reads the window's key events. Here a key needs the focus, so the page takes it back once nothing
            // has it: a touch cleared it, or the button that had it left with the controls.
            .onReceive(NotificationCenter.default.publisher(for: UIFocusSystem.didUpdateNotification)) { _ in
                takeFocusBack()
            }
            .onChange(of: isFocused) { _, hasFocus in
                if !hasFocus { takeFocusBack() }
            }
            #endif
            .modifier(EpisodeKeyListener(latest: latest))
            #if os(macOS)
            // The window's key events come first, so the keys work after a click took the focus from the page, and the
            // menu's items, which show the same keys, don't act on them again.
            .background(WindowKeyMonitor(scope: .pageWithControls, onKey: handleWindowKey))
            #endif
            .onChange(of: shortcuts, initial: true) { _, supported in
                EpisodePlayerCommandTarget.shared.set(owner: owner, shortcuts: supported) { [latest] shortcut, isRepeat in
                    latest.onPress?(shortcut, isRepeat)
                }
            }
            .onDisappear { EpisodePlayerCommandTarget.shared.clear(owner: owner) }
    }

    #if os(iOS)
    private func takeFocusBack() {
        let isFocusElsewhere = UIApplication.shared.connectedScenes
            .compactMap { ($0 as? UIWindowScene)?.focusSystem?.focusedItem }
            .contains { _ in true }
        if isEnabled, !isFocused, !isFocusElsewhere { isFocused = true }
    }
    #endif

    #if os(macOS)
    private static let escapeKeyCode: UInt16 = 53

    private func handleWindowKey(_ event: NSEvent) -> Bool {
        guard isEnabled, let window = event.window, window.attachedSheet == nil else { return false }
        if event.keyCode == Self.escapeKeyCode { return onEscape() }
        guard let key = EpisodePlayerKey(event: event) else { return false }
        // A focused control uses the key first, and what it leaves comes back through onKeyPress. It goes to the window
        // from here, since the menu, which shows the same key, would take it on the way.
        let isControlFocused = window.firstResponder is NSControl || (!isFocused && window.firstResponder !== window)
        if key.isUsedByControls, isControlFocused {
            window.sendEvent(event)
            return true
        }
        return latest.handle(key, isRepeat: event.isARepeat)
    }
    #endif
}

#if os(macOS)
extension EpisodePlayerKey {
    init?(event: NSEvent) {
        let key: KeyEquivalent = switch event.specialKey {
        case .leftArrow: .leftArrow
        case .rightArrow: .rightArrow
        case .upArrow: .upArrow
        case .downArrow: .downArrow
        case .home: .home
        case .end: .end
        default: KeyEquivalent(event.characters?.first ?? "\0")
        }
        var modifiers: EventModifiers = []
        if event.modifierFlags.contains(.command) { modifiers.insert(.command) }
        if event.modifierFlags.contains(.control) { modifiers.insert(.control) }
        if event.modifierFlags.contains(.option) { modifiers.insert(.option) }
        if event.modifierFlags.contains(.shift) { modifiers.insert(.shift) }
        self.init(key: key, characters: event.characters ?? "", modifiers: modifiers)
    }
}
#endif

extension View {
    /// Escape on an iPad's or an iPhone's keyboard, which reaches no `onKeyPress` and closes no sheet by itself there.
    /// The Mac closes its sheets and popovers with it.
    @ViewBuilder
    func onEscapeKey(isEnabled: Bool = true, perform action: @escaping () -> Void) -> some View {
        #if os(iOS)
        background {
            if isEnabled {
                Button(action: action) { EmptyView() }
                    .keyboardShortcut(.escape, modifiers: [])
                    .opacity(0)
                    .accessibilityHidden(true)
            }
        }
        #else
        self
        #endif
    }

    func episodePlayerKeys(
        shortcuts: [EpisodePlayerShortcutUiModel],
        onPress: @escaping (EpisodePlayerShortcut, _ isRepeat: Bool) -> Void,
        onPercentPress: @escaping (Int) -> Void,
        isEscapeEnabled: Bool,
        onEscape: @escaping () -> Bool
    ) -> some View {
        modifier(EpisodePlayerKeysModifier(
            shortcuts: shortcuts,
            onPress: onPress,
            onPercentPress: onPercentPress,
            isEscapeEnabled: isEscapeEnabled,
            onEscape: onEscape
        ))
    }
}

/// The last skip a key made, back when negative, which the stage shows as it shows a double tap's.
struct EpisodeKeySkip: Equatable {
    let seconds: Int
    let id: Int
}

extension EnvironmentValues {
    @Entry var episodeKeySkip: EpisodeKeySkip?
}
