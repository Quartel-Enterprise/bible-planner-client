import Shared
import SwiftUI

/// The thumbs up and down in one capsule split by a line, as YouTube draws them, with no count: the chosen one is filled.
/// Tapping it again clears the vote; the ViewModel decides that, and opens the login when signed out.
struct EpisodeWatchVoteCapsule: View {
    let vote: EpisodeVoteModel?
    let strings: EpisodePlayerText
    let onEvent: (any EpisodePlayerUiEvent) -> Void

    var body: some View {
        HStack(spacing: 0) {
            thumb(.like, systemImage: "hand.thumbsup", title: strings.text("like"))
            Divider()
                .frame(height: 18)
            thumb(.dislike, systemImage: "hand.thumbsdown", title: strings.text("dislike"))
        }
        .frame(minHeight: 36)
        .background(Color(uiColor: .tertiarySystemFill), in: Capsule())
        .fixedSize()
    }

    private func thumb(_ thumbVote: EpisodeVoteModel, systemImage: String, title: String) -> some View {
        let isSelected = vote == thumbVote
        return Button {
            onEvent(EpisodePlayerUiEventOnVoteClick(vote: thumbVote))
        } label: {
            Image(systemName: isSelected ? "\(systemImage).fill" : systemImage)
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(isSelected ? Color.accentColor : Color.primary)
                .frame(width: 44)
                .frame(minHeight: 36)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(title)
        .help(title)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }
}
