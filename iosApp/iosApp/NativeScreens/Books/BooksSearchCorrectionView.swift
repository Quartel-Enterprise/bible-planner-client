import Shared
import SwiftUI

/// Shown above the results when nothing matched the search as typed: which book's results are shown instead, and
/// the other names just as close, which replace the search text when tapped.
struct BooksSearchCorrectionView: View {
    let correction: BookSearchCorrectionModel
    let strings: BooksText
    let onEvent: (BooksUiEvent) -> Void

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
                    ForEach(correction.suggestions, id: \.id) { suggestion in
                        Button(suggestion.name) {
                            onEvent(BooksUiEventOnSearchSuggestionClick(suggestion: suggestion))
                        }
                        .buttonStyle(.bordered)
                        .buttonBorderShape(.capsule)
                    }
                }
            }
        }
    }
}
