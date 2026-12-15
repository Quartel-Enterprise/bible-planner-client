import Shared
import SwiftUI

/// "In this episode": the episode's named parts under its actions, closed until opened so the series stays in view.
/// A tap on a part jumps to its start. Left out for an episode whose file names no parts.
struct EpisodeWatchParts: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    /// The episode whose parts are open, so another episode starts with the section closed, as on the other platforms,
    /// even when it shows no parts until its files load (an `onChange` on the hidden section would never fire then).
    @State private var expandedEpisodeNumber: Int32?

    private var isExpanded: Bool {
        expandedEpisodeNumber == state.episodeNumber
    }

    var body: some View {
        if !state.timelineParts.isEmpty {
            VStack(spacing: 0) {
                header
                if isExpanded {
                    rows
                        .padding(EdgeInsets(top: 0, leading: 8, bottom: 8, trailing: 8))
                        .transition(.opacity)
                }
            }
            .background(GroupedCard.background, in: RoundedRectangle(cornerRadius: GroupedCard.cornerRadius, style: .continuous))
            .clipShape(RoundedRectangle(cornerRadius: GroupedCard.cornerRadius, style: .continuous))
        }
    }

    private var header: some View {
        Button {
            let isExpanding = !isExpanded
            withAnimation(.easeInOut(duration: 0.25)) {
                expandedEpisodeNumber = isExpanding ? state.episodeNumber : nil
            }
            onEvent(EpisodePlayerUiEventOnTimelinePartsToggle(isExpanded: isExpanding))
        } label: {
            HStack(spacing: 10) {
                Text(strings.text("parts"))
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(.primary)
                    .frame(maxWidth: .infinity, alignment: .leading)
                Image(systemName: isExpanded ? "chevron.up" : "chevron.down")
                    .font(.subheadline.weight(.semibold))
                    .foregroundStyle(.secondary)
                    .accessibilityHidden(true)
            }
            .padding(.horizontal, 16)
            .frame(minHeight: 48)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(.isHeader)
        .accessibilityValue(strings.text(isExpanded ? "parts_expanded" : "parts_collapsed"))
    }

    private var rows: some View {
        VStack(spacing: 0) {
            ForEach(Array(state.timelineParts.enumerated()), id: \.element.lineNumber) { index, part in
                EpisodeWatchPartRow(
                    part: part,
                    isCurrent: state.currentTimelinePartIndex?.intValue == index,
                    strings: strings
                ) {
                    onEvent(EpisodePlayerUiEventOnTimelinePartClick(lineNumber: part.lineNumber))
                }
            }
        }
    }
}

/// The current part is tinted, as the transcript's current line is, with bars that say it is the one playing.
private struct EpisodeWatchPartRow: View {
    let part: EpisodeTimelinePartUiModel
    let isCurrent: Bool
    let strings: EpisodePlayerText
    let action: () -> Void

    /// The times' column grows with Dynamic Type, so "12:34" stays on one line and the titles stay aligned.
    @ScaledMetric(relativeTo: .subheadline) private var timeWidth: CGFloat = 48

    var body: some View {
        Button(action: action) {
            HStack(spacing: 12) {
                Text(strings.clock(NativeEpisodePlayer.shared.getPartStartSeconds(part: part)))
                    .font(.subheadline.weight(.semibold))
                    .monospacedDigit()
                    .lineLimit(1)
                    .foregroundStyle(isCurrent ? Color.primary : Color.accentColor)
                    .frame(minWidth: timeWidth, alignment: .leading)
                Text(part.title)
                    .font(.subheadline.weight(isCurrent ? .semibold : .regular))
                    .foregroundStyle(.primary)
                    .multilineTextAlignment(.leading)
                    .frame(maxWidth: .infinity, alignment: .leading)
                if isCurrent {
                    Image(systemName: "waveform")
                        .font(.caption.weight(.semibold))
                        .foregroundStyle(Color.accentColor)
                        .accessibilityHidden(true)
                }
            }
            .padding(.horizontal, 8)
            .padding(.vertical, 10)
            .frame(minHeight: 44)
            .background(
                isCurrent ? Color.accentColor.opacity(0.14) : Color.clear,
                in: RoundedRectangle(cornerRadius: 12, style: .continuous)
            )
            .contentShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(isCurrent ? .isSelected : [])
        .accessibilityValue(isCurrent ? strings.text("part_current") : "")
    }
}
