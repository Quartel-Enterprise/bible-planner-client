import SwiftUI

/// Nothing to play on. The button brings up the system's own list of headphones.
struct WatchNoOutputPage: View {
    let onChooseClick: () -> Void

    var body: some View {
        WatchMessagePage(
            symbol: "headphones",
            title: WatchText.text("listening_no_output_title"),
            note: WatchText.text("listening_no_output_note"),
            buttonText: WatchText.text("listening_choose_headphones"),
            onButtonClick: onChooseClick
        )
    }
}

struct WatchPreparingPage: View {
    let title: String
    let name: String?

    var body: some View {
        WatchCenteredPage {
            ProgressView()
                .padding(.bottom, 8)
            Text(title)
                .font(.headline)
            if let name {
                Text(name)
                    .font(.footnote)
                    .foregroundStyle(.secondary)
            }
        }
    }
}

struct WatchFinishedMessage: View {
    let title: String
    let note: String

    var body: some View {
        Image(systemName: "checkmark")
            .font(.title2.weight(.semibold))
            .foregroundStyle(.tint)
            .padding(.bottom, 4)
            .accessibilityHidden(true)
        Text(title)
            .font(.title3.bold())
        Text(note)
            .font(.footnote)
            .foregroundStyle(.secondary)
    }
}

/// The second choice of a page whose main button is at the bottom.
struct WatchSmallButton: View {
    let text: String
    let onClick: () -> Void

    var body: some View {
        Button(text, action: onClick)
            .buttonStyle(.bordered)
            .buttonBorderShape(.capsule)
            .controlSize(.small)
            .fixedSize()
            .padding(.top, 8)
    }
}
