import Shared
import SwiftUI

/// What was read of the book: in the progress card, and under the cover where the page has one.
struct BookReadingProgress: View {
    let state: BookDetailsUiStateSuccess
    let count: Text

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(alignment: .firstTextBaseline) {
                count
                    .contentTransition(.numericText())
                Spacer(minLength: 8)
                Text(Int(state.readPercentage).formatted(.percent))
                    .font(.title2.bold())
                    .foregroundStyle(Color.accentColor)
                    .contentTransition(.numericText())
            }
            .monospacedDigit()
            ProgressView(value: Double(state.progress))
                .tint(.accentColor)
        }
        .accessibilityElement(children: .combine)
        .animation(.default, value: state.readChaptersCount)
    }
}
