import Shared
import SwiftUI

/// Shown above the results when nothing matched the search as typed: which name's results (a book, a series, a Bible
/// version) are shown instead, and the other names just as close, which replace the search text when tapped. Key is
/// the list's id type (BookId, or the version id's NSString).
struct SearchCorrectionView<Key: AnyObject>: View {
    let correction: SearchCorrectionModel<Key>
    let strings: SearchText
    let onSuggestionClick: (SearchSuggestionModel<Key>) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text(strings.searchShowing(name: correction.shownName, typed: correction.typedQuery))
                .font(.subheadline)
                .frame(maxWidth: .infinity, alignment: .leading)
                .accessibilityAddTraits(.updatesFrequently)
            if !correction.suggestions.isEmpty {
                StudyFlowLayout(spacing: 8).callAsFunction {
                    Text(strings.text("search_did_you_mean"))
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                        .frame(minHeight: 34)
                    ForEach(correction.suggestions, id: \.self) { suggestion in
                        Button(suggestion.name) {
                            onSuggestionClick(suggestion)
                        }
                        .buttonStyle(.bordered)
                        .buttonBorderShape(.capsule)
                    }
                }
            }
        }
    }
}
