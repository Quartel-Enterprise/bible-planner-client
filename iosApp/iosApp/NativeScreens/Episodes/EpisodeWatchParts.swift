import Shared
import SwiftUI

/// "In this episode": the episode's named parts under its actions, closed until opened so the series stays in view.
/// A tap on a part jumps to its start. Left out for an episode whose file names no parts.
struct EpisodeWatchParts: View {
    let state: EpisodePlayerUiStateLoaded
    let strings: EpisodePlayerText
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    @State private var isExpanded = false

    var body: some View {
        if !state.timelineParts.isEmpty {
            VStack(spacing: 0) {
                Button {
                    withAnimation(.easeInOut(duration: 0.25)) { isExpanded.toggle() }
                    onEvent(EpisodePlayerUiEventOnTimelinePartsToggle(isExpanded: isExpanded))
                } label: {
                    HStack(spacing: 10) {
                        Text(strings.text("parts"))
                            .font(.subheadline.weight(.semibold))
                            .foregroundStyle(.primary)
                            .frame(maxWidth: .infinity, alignment: .leading)
                        Image(systemName: isExpanded ? "chevron.up" : "chevron.down")
                            .font(.subheadline.weight(.semibold))
                            .foregroundStyle(.secondary)
                    }
                    .padding(.horizontal, 16)
                    .frame(minHeight: 48)
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityAddTraits(.isHeader)
                .accessibilityValue(strings.text(isExpanded ? "parts_expanded" : "parts_collapsed"))
                if isExpanded {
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
                    .padding(EdgeInsets(top: 0, leading: 8, bottom: 8, trailing: 8))
                    .transition(.opacity)
                }
            }
            .background(GroupedCard.background, in: RoundedRectangle(cornerRadius: GroupedCard.cornerRadius, style: .continuous))
            .clipShape(RoundedRectangle(cornerRadius: GroupedCard.cornerRadius, style: .continuous))
        }
    }
}

/// The current part is tinted, as the transcript's current line is, with bars that say it is the one playing.
private struct EpisodeWatchPartRow: View {
    let part: EpisodeTimelinePartUiModel
    let isCurrent: Bool
    let strings: EpisodePlayerText
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 12) {
                Text(strings.clock(NativeEpisodePlayer.shared.getPartStartSeconds(part: part)))
                    .font(.subheadline.weight(.semibold))
                    .monospacedDigit()
                    .foregroundStyle(isCurrent ? Color.primary : Color.accentColor)
                    .frame(width: 48, alignment: .leading)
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
