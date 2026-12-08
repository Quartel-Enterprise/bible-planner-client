import Shared
import SwiftUI

/// The episode's lines, following the one being spoken with the one before it in view as context. A tap on a line
/// jumps to it. A person scrolling the transcript reads on: it follows the speech again a few seconds after they stop.
struct EpisodeTranscriptList: View {
    private static let manualScrollFollowPause: TimeInterval = 4
    private static let hintId = -1

    let lines: [EpisodeTranscriptLineUiModel]
    let currentLineNumber: Int32?
    let strings: EpisodePlayerText
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    @State private var isUserScrolling = false
    @State private var followPausedUntil: Date?

    var body: some View {
        let speakerIds = lines.map(\.speakerId).uniqued()
        ScrollViewReader { proxy in
            ScrollView {
                LazyVStack(alignment: .leading, spacing: 4) {
                    Text(strings.text("transcript_hint"))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                        .padding(.bottom, 8)
                        .id(Self.hintId)
                    ForEach(lines, id: \.number) { line in
                        EpisodeTranscriptLine(
                            line: line,
                            isCurrent: line.number == currentLineNumber,
                            // Each voice keeps its own color, so a conversation reads at a glance.
                            speakerColor: (speakerIds.firstIndex(of: line.speakerId) ?? 0) % 2 == 0
                                ? Color.accentColor
                                : Color.orange,
                            strings: strings
                        ) {
                            onEvent(EpisodePlayerUiEventOnTranscriptLineClick(lineNumber: line.number))
                        }
                        .id(Int(line.number))
                    }
                }
                .scrollTargetLayout()
            }
            .onScrollPhaseChange { oldPhase, newPhase in
                isUserScrolling = newPhase == .interacting || newPhase == .decelerating
                if newPhase == .idle, oldPhase == .interacting || oldPhase == .decelerating {
                    followPausedUntil = Date().addingTimeInterval(Self.manualScrollFollowPause)
                }
            }
            .onChange(of: currentLineNumber, initial: true) { _, lineNumber in
                follow(lineNumber, proxy: proxy)
            }
        }
    }

    private func follow(_ lineNumber: Int32?, proxy: ScrollViewProxy) {
        guard let lineNumber, let index = lines.firstIndex(where: { $0.number == lineNumber }) else { return }
        if isUserScrolling { return }
        if let followPausedUntil, followPausedUntil > Date() { return }
        // The line before the current one stays in view as context; the first line keeps the hint above it.
        let targetId = index > 0 ? Int(lines[index - 1].number) : Self.hintId
        withAnimation(.easeInOut(duration: 0.35)) {
            proxy.scrollTo(targetId, anchor: .top)
        }
    }
}

private struct EpisodeTranscriptLine: View {
    let line: EpisodeTranscriptLineUiModel
    let isCurrent: Bool
    let speakerColor: Color
    let strings: EpisodePlayerText
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            VStack(alignment: .leading, spacing: 2) {
                HStack(spacing: 8) {
                    Text(line.speakerName)
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(speakerColor)
                    Text(strings.clock(NativeEpisodePlayer.shared.getStartSeconds(line: line)))
                        .font(.caption)
                        .monospacedDigit()
                        .foregroundStyle(.secondary)
                }
                Text(line.text)
                    .font(.body.weight(isCurrent ? .semibold : .regular))
                    .foregroundStyle(.primary)
                    .multilineTextAlignment(.leading)
            }
            .padding(.horizontal, 12)
            .padding(.vertical, 8)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(
                isCurrent ? Color.accentColor.opacity(0.14) : Color.clear,
                in: RoundedRectangle(cornerRadius: 12)
            )
            .contentShape(RoundedRectangle(cornerRadius: 12))
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(isCurrent ? .isSelected : [])
    }
}

private extension Array where Element: Hashable {
    /// The elements in their order, each one once.
    func uniqued() -> [Element] {
        var seen = Set<Element>()
        return filter { seen.insert($0).inserted }
    }
}
