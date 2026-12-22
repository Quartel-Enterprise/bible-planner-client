import GameController
import Shared
import SwiftUI

/// The list of the player's keys, grouped as the shared shortcuts are. A key that can change is a button: the next key
/// pressed takes its place, unless the player can't use it or another shortcut has it, which the row then says.
struct EpisodePlayerShortcutsList: View {
    let shortcuts: [EpisodePlayerShortcutUiModel]
    let edit: EpisodePlayerShortcutEditUiModel?
    let isAnyChanged: Bool
    let strings: EpisodePlayerText
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        Section {
            rows(of: .playback)
        } header: {
            VStack(alignment: .leading, spacing: 12) {
                Text(strings.text("shortcuts_hint"))
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
                Text(strings.text("shortcuts_playback"))
            }
        }
        Section(strings.text("shortcuts_picture")) {
            rows(of: .pictureAndSound)
        }
        Section {
            Button(strings.text("shortcuts_restore")) {
                onEvent(EpisodePlayerShortcutEditUiEventOnRestoreDefaultsClick.shared)
            }
            .disabled(!isAnyChanged)
        }
    }

    private func rows(of group: EpisodePlayerShortcutGroup) -> some View {
        ForEach(shortcuts.filter { $0.shortcut.group == group }, id: \.shortcut.name) { item in
            EpisodePlayerShortcutRow(
                item: item,
                edit: edit?.shortcut == item.shortcut ? edit : nil,
                strings: strings,
                onEvent: onEvent
            )
        }
    }
}

/// The buttons under a key being changed.
private enum EpisodePlayerShortcutEditAction: Hashable {
    case cancel
    case replace

    var event: any EpisodePlayerUiEvent {
        switch self {
        case .cancel: EpisodePlayerShortcutEditUiEventOnCancelClick.shared
        case .replace: EpisodePlayerShortcutEditUiEventOnReplaceClick.shared
        }
    }
}

private struct EpisodePlayerShortcutRow: View {
    private static let digitsCap = "0–9"

    let item: EpisodePlayerShortcutUiModel
    let edit: EpisodePlayerShortcutEditUiModel?
    let strings: EpisodePlayerText
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    @FocusState private var focusedAction: EpisodePlayerShortcutEditAction?

    /// The keys, and nil for each one another shortcut took.
    private var slots: [String?] {
        item.keys + Array(repeating: nil, count: Int(item.emptySlotCount))
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            LabeledContent(strings.shortcut(item.shortcut)) {
                HStack(spacing: 6) {
                    if item.shortcut == .seekToPercent {
                        KeyCaps(texts: [Self.digitsCap], color: .secondary)
                            .accessibilityLabel(strings.text("key_digits"))
                    } else {
                        ForEach(Array(slots.enumerated()), id: \.offset) { index, key in
                            if index > 0 { Text(strings.text("key_or")) }
                            slot(key, isEdited: edit != nil && index == slots.firstIndex(of: edit?.key))
                        }
                    }
                }
                .font(.footnote)
            }
            if let edit {
                EpisodePlayerShortcutEditMessage(
                    edit: edit,
                    strings: strings,
                    focusedAction: $focusedAction,
                    onEvent: onEvent
                )
            }
        }
    }

    @ViewBuilder
    private func slot(_ key: String?, isEdited: Bool) -> some View {
        if isEdited {
            EpisodePlayerNewKey(
                shortcutName: strings.shortcut(item.shortcut),
                isConflict: edit?.refusal is EpisodePlayerShortcutRefusalConflict,
                focusedAction: $focusedAction,
                strings: strings,
                onEvent: onEvent
            )
        } else if item.shortcut.isEditable {
            Button {
                onEvent(EpisodePlayerShortcutEditUiEventOnKeyClick(shortcut: item.shortcut, key: key))
            } label: {
                keyLabel(key, color: .primary)
                    .contentShape(Rectangle())
            }
            // Borderless, or a tap on the row would press every key in it.
            .buttonStyle(.borderless)
            .help(strings.text("shortcut_change_key"))
            .accessibilityLabel("\(strings.shortcut(item.shortcut)): \(spokenKey(key))")
            .accessibilityHint(strings.text("shortcut_change_key"))
        } else {
            keyLabel(key, color: .secondary)
                .accessibilityLabel(spokenKey(key))
        }
    }

    @ViewBuilder
    private func keyLabel(_ key: String?, color: Color) -> some View {
        if let key {
            KeyCaps(texts: EpisodePlayerKey(name: key).caps(strings: strings).texts, color: color)
        } else {
            Text(strings.text("shortcut_no_key"))
                .foregroundStyle(color)
        }
    }

    private func spokenKey(_ key: String?) -> String {
        key.map { EpisodePlayerKey(name: $0).caps(strings: strings).spoken } ?? strings.text("shortcut_no_key")
    }
}

/// Where the new key is waited for. It reads the key before the list does, so the arrows don't scroll it. Return answers
/// "Replace" to a conflict, Escape leaves the key as it was, and Tab goes on to the buttons.
private struct EpisodePlayerNewKey: View {
    let shortcutName: String
    let isConflict: Bool
    let focusedAction: FocusState<EpisodePlayerShortcutEditAction?>.Binding
    let strings: EpisodePlayerText
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    @FocusState private var isFocused: Bool

    private var spokenPrompt: String {
        "\(shortcutName): \(strings.text("shortcut_press_key"))"
    }

    var body: some View {
        Text(strings.text("shortcut_press_key"))
            .foregroundStyle(Color.accentColor)
            .padding(.horizontal, 8)
            .frame(minHeight: 24)
            .overlay {
                RoundedRectangle(cornerRadius: 6, style: .continuous).strokeBorder(Color.accentColor)
            }
            .accessibilityLabel(spokenPrompt)
            .onAppear { AccessibilityNotification.Announcement(spokenPrompt).post() }
            #if os(macOS)
            .background(WindowKeyMonitor(scope: .pageWithControls, onKey: handle))
            #else
            .focusable()
            .focusEffectDisabled()
            .focused($isFocused)
            .onAppear { isFocused = true }
            .onKeyPress(phases: .down) { press in
                guard press.key != .tab else { return .ignored }
                // Escape reaches this box before the sheet's own shortcut, so it ends the change here.
                if press.key == .escape {
                    onEvent(EpisodePlayerShortcutEditUiEventOnCancelClick.shared)
                    return .handled
                }
                if press.key == .return, isConflict {
                    onEvent(EpisodePlayerShortcutEditUiEventOnReplaceClick.shared)
                    return .handled
                }
                send(EpisodePlayerKey(key: press.key, characters: press.characters, modifiers: press.modifiers))
                return press.modifiers.contains(.command) ? .ignored : .handled
            }
            #endif
    }

    private func send(_ key: EpisodePlayerKey?) {
        onEvent(EpisodePlayerShortcutEditUiEventOnNewKeyPress(key: key?.name))
    }

    #if os(macOS)
    private static let escapeKeyCode: UInt16 = 53
    private static let returnKeyCode: UInt16 = 36
    private static let tabKeyCode: UInt16 = 48
    private static let spaceKeyCode: UInt16 = 49

    private func handle(_ event: NSEvent) -> Bool {
        if event.keyCode == Self.tabKeyCode {
            // From the box straight to its buttons: nothing has the focus yet, so Tab would start from the list's top.
            guard focusedAction.wrappedValue == nil else { return false }
            focusedAction.wrappedValue = .cancel
            return true
        }
        guard !event.isARepeat else { return true }
        // The window's keys come here before the button Tab went to, which Space and Return press.
        if let action = focusedAction.wrappedValue, event.keyCode == Self.spaceKeyCode || event.keyCode == Self.returnKeyCode {
            onEvent(action.event)
            return true
        }
        switch event.keyCode {
        case Self.escapeKeyCode:
            onEvent(EpisodePlayerShortcutEditUiEventOnCancelClick.shared)
        case Self.returnKeyCode where isConflict:
            onEvent(EpisodePlayerShortcutEditUiEventOnReplaceClick.shared)
        default:
            send(EpisodePlayerKey(event: event))
            // The app's own commands, such as quitting, still work.
            return !event.modifierFlags.contains(.command)
        }
        return true
    }
    #endif
}

/// Why the last key wasn't taken, and the way out of the change without a key.
private struct EpisodePlayerShortcutEditMessage: View {
    let edit: EpisodePlayerShortcutEditUiModel
    let strings: EpisodePlayerText
    let focusedAction: FocusState<EpisodePlayerShortcutEditAction?>.Binding
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    private var message: String? {
        switch edit.refusal {
        case is EpisodePlayerShortcutRefusalUnsupported:
            strings.text("shortcut_unsupported")
        case let reserved as EpisodePlayerShortcutRefusalReserved:
            strings.format("shortcut_reserved", spoken(reserved.key))
        case let conflict as EpisodePlayerShortcutRefusalConflict:
            strings.format("shortcut_conflict", spoken(conflict.key), strings.shortcut(conflict.shortcut))
        default:
            nil
        }
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            if let message {
                Text(message)
                    .font(.footnote)
                    .foregroundStyle(.red)
                    .fixedSize(horizontal: false, vertical: true)
            }
            HStack(spacing: 8) {
                Spacer()
                Button(strings.text("cancel")) { onEvent(EpisodePlayerShortcutEditAction.cancel.event) }
                    .takesFocus()
                    .focused(focusedAction, equals: .cancel)
                if edit.refusal is EpisodePlayerShortcutRefusalConflict {
                    Button(strings.text("shortcut_replace")) { onEvent(EpisodePlayerShortcutEditAction.replace.event) }
                        .takesFocus()
                        .focused(focusedAction, equals: .replace)
                    .buttonStyle(.borderedProminent)
                }
            }
            .buttonStyle(.bordered)
            .controlSize(.small)
        }
        .onChange(of: message, initial: true) { _, message in
            if let message { AccessibilityNotification.Announcement(message).post() }
        }
    }

    private func spoken(_ key: String) -> String {
        EpisodePlayerKey(name: key).caps(strings: strings).spoken
    }
}

private extension View {
    /// On the Mac a button takes the focus only with the system's keyboard navigation on, which few people turn on.
    func takesFocus() -> some View {
        #if os(macOS)
        focusable()
        #else
        self
        #endif
    }
}

/// `color` tells the keys that can change, drawn as text, from the ones that can't.
private struct KeyCaps: View {
    let texts: [String]
    let color: Color

    var body: some View {
        HStack(spacing: 4) {
            ForEach(texts, id: \.self) { text in
                Text(verbatim: text)
                    .font(.footnote.weight(.medium))
                    .foregroundStyle(color)
                    .padding(.horizontal, 7)
                    .frame(minWidth: 26, minHeight: 24)
                    .background(Color.primary.opacity(0.1), in: RoundedRectangle(cornerRadius: 6, style: .continuous))
            }
        }
        .accessibilityElement(children: .ignore)
    }
}

/// Whether the device has a keyboard to press keys on: always on a Mac, and on an iPad or iPhone while one is connected.
struct HardwareKeyboardReader: ViewModifier {
    @Binding var isConnected: Bool

    func body(content: Content) -> some View {
        #if os(macOS)
        content.onAppear { isConnected = true }
        #else
        content
            .onAppear { isConnected = GCKeyboard.coalesced != nil }
            .onReceive(NotificationCenter.default.publisher(for: .GCKeyboardDidConnect)) { _ in isConnected = true }
            .onReceive(NotificationCenter.default.publisher(for: .GCKeyboardDidDisconnect)) { _ in
                isConnected = GCKeyboard.coalesced != nil
            }
        #endif
    }
}
