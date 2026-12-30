import SwiftUI

/// Says why there is nothing to show, or what is missing, with a button for what to do about it.
struct WatchMessagePage<Extra: View>: View {
    let symbol: String
    let title: String
    let note: String?
    let buttonText: String
    let onButtonClick: () -> Void
    @ViewBuilder let extra: Extra

    var body: some View {
        WatchButtonPage(buttonText: buttonText, emphasis: .primary, onButtonClick: onButtonClick) {
            WatchMessage(symbol: symbol, title: title, note: note)
            extra
        }
    }
}

struct WatchMessage: View {
    let symbol: String?
    let title: String
    let note: String?

    var body: some View {
        if let symbol {
            Image(systemName: symbol)
                .font(.title2)
                .foregroundStyle(.secondary)
                .padding(.bottom, 4)
                .accessibilityHidden(true)
        }
        Text(title)
            .font(.headline)
        if let note {
            Text(note)
                .font(.footnote)
                .foregroundStyle(.secondary)
        }
    }
}

extension WatchMessagePage where Extra == EmptyView {
    init(symbol: String, title: String, note: String?, buttonText: String, onButtonClick: @escaping () -> Void) {
        self.init(symbol: symbol, title: title, note: note, buttonText: buttonText, onButtonClick: onButtonClick) {
            EmptyView()
        }
    }
}
