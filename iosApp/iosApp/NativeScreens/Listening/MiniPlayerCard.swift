import SwiftUI

/// The card the chapter's and the episode's mini players share: the progress as a line along its top (its room kept
/// empty without one, an episode that can't load) and the row of controls under it, in glass.
struct MiniPlayerCard<Row: View>: View {
    private static var cornerRadius: CGFloat { 26 }
    /// The room either side of the card, which the root's minimize of the watch page lands inside.
    static var horizontalPadding: CGFloat { 16 }

    let progress: Float?
    @ViewBuilder let row: () -> Row

    var body: some View {
        VStack(spacing: 0) {
            ProgressView(value: Double(min(max(progress ?? 0, 0), 1)))
                .progressViewStyle(.linear)
                .animation(.linear(duration: 0.25), value: progress)
                .opacity(progress == nil ? 0 : 1)
                // Inside the card's rounded corners, which would cut the bar's ends.
                .padding(.horizontal, 20)
                .padding(.top, 8)
                .accessibilityHidden(true)
            row()
        }
        .clipShape(RoundedRectangle(cornerRadius: Self.cornerRadius))
        .glassCard(cornerRadius: Self.cornerRadius)
        .frame(maxWidth: 640)
        .padding(.horizontal, Self.horizontalPadding)
        .padding(.top, 8)
        .frame(maxWidth: .infinity)
    }
}

/// A mini player's row: what it plays and its controls, then the button that stops it. The tab bar's accessory draws
/// the row alone, inside its own glass capsule.
struct MiniPlayerRow<Content: View>: View {
    let closeLabel: String
    let onClose: () -> Void
    @ViewBuilder let content: () -> Content

    var body: some View {
        HStack(spacing: 8) {
            content()
            Button(action: onClose) {
                Image(systemName: "xmark")
                    .font(.body.weight(.semibold))
                    .foregroundStyle(.secondary)
                    .frame(width: 44, height: 44)
            }
            .buttonStyle(.plain)
            .accessibilityLabel(closeLabel)
        }
        .padding(.leading, MiniPlayerRowLayout.leadingPadding)
        .padding(.trailing, 4)
        .padding(.vertical, MiniPlayerRowLayout.verticalPadding)
    }
}

/// The row's room inside the card, which the root's minimize of the watch page aims at too.
enum MiniPlayerRowLayout {
    static let leadingPadding: CGFloat = 12
    static let verticalPadding: CGFloat = 6
    /// The row's controls are 44 points tall; their middle sits this far above the card's bottom.
    static let centerFromBottom: CGFloat = verticalPadding + 22
}

/// The text of a mini player, which opens its player; `isPlaying` adds the playing indicator, nil leaves it out.
struct MiniPlayerTitleButton: View {
    let title: String
    let subtitle: String
    let isPlaying: Bool?
    let openHint: String
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            VStack(alignment: .leading, spacing: 2) {
                HStack(spacing: 6) {
                    Text(title)
                        .font(.subheadline.weight(.semibold))
                        .lineLimit(1)
                    if let isPlaying {
                        Image(systemName: "waveform")
                            .font(.caption)
                            .foregroundStyle(.tint)
                            .symbolEffect(.variableColor.iterative, isActive: isPlaying)
                            .accessibilityHidden(true)
                    }
                }
                Text(subtitle)
                    .font(.caption)
                    .foregroundStyle(.secondary)
                    .lineLimit(1)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .combine)
        .accessibilityHint(openHint)
    }
}

/// A mini player's round play or pause button, tonal: the screens leave the fill to their main action.
struct MiniPlayerPlayButton: View {
    static let size: CGFloat = 40

    let systemImage: String
    let label: String
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Image(systemName: systemImage)
                .contentTransition(.symbolEffect(.replace))
                .frame(width: Self.size, height: Self.size)
                .background(.fill.tertiary, in: Circle())
                .contentShape(Circle())
        }
        .buttonStyle(.borderless)
        .accessibilityLabel(label)
    }
}
