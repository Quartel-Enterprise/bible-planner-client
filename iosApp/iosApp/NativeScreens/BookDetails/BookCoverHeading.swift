import Shared
import SwiftUI

/// The passages a cover was inspired by, each opening the reader at its verses.
struct BookCoverPassages: View {
    /// Without the book's name, in the order they are read out.
    let references: [String]
    let strings: BookDetailsText
    let onReferenceClick: (String) -> Void

    private static let linkReach: CGFloat = 12

    var body: some View {
        // Why: the sentence needs the book's name, which loads a moment after the book.
        if !references.isEmpty, !strings.bookName.isEmpty {
            StudyFlowLayout(spacing: 4).callAsFunction {
                ForEach(strings.coverPassages(references)) { piece in
                    if let reference = piece.reference {
                        link(piece.text, to: reference, followedBy: piece.punctuation)
                    } else {
                        Text(piece.text)
                            // The first words say what the links are; "and" says nothing by itself.
                            .accessibilityHidden(piece.id > 0)
                    }
                }
            }
            .font(.subheadline)
        }
    }

    /// A button of its own and not a link inside the text, so each one is reached and pressed by itself.
    private func link(_ text: String, to reference: String, followedBy punctuation: String) -> some View {
        HStack(alignment: .firstTextBaseline, spacing: 0) {
            Button {
                onReferenceClick(reference)
            } label: {
                Text(text)
                    .fontWeight(.semibold)
                    .foregroundStyle(Color.accentColor)
                    // Taller than its line, for a finger.
                    .padding(.vertical, Self.linkReach)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .padding(.vertical, -Self.linkReach)
            // Not the link trait: with it the Mac offers no press.
            .accessibilityLabel(strings.passageName(reference))
            if !punctuation.isEmpty {
                Text(punctuation)
                    .accessibilityHidden(true)
            }
        }
    }
}

/// The book's name and what was read of it, in place of the progress card where the page has its cover.
struct BookCoverProgress: View {
    let state: BookDetailsUiStateSuccess
    let strings: BookDetailsText

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(alignment: .firstTextBaseline) {
                Text(strings.coverReadCount(read: state.readChaptersCount, total: state.totalChaptersCount))
                    .foregroundStyle(.secondary)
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
