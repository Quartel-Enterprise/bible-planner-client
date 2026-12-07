import Shared
import SwiftUI

/// The passages a search typed as a reference ("gn 1:13") can mean, each opening the reader there.
struct BooksPassageRow: View {
    let passage: BookPassageModel
    let strings: BooksText
    let onEvent: (BooksUiEvent) -> Void

    var body: some View {
        Button {
            onEvent(BooksUiEventOnPassageClick(passage: passage))
        } label: {
            HStack(spacing: 14) {
                Image(systemName: "arrow.right")
                    .font(.body.weight(.semibold))
                    .foregroundStyle(.tint)
                    .frame(width: 40, height: 40)
                    .background(.fill.tertiary, in: RoundedRectangle(cornerRadius: 10, style: .continuous))
                    .accessibilityHidden(true)
                VStack(alignment: .leading, spacing: 2) {
                    Text(passage.title)
                        .font(.body.weight(.semibold))
                        .foregroundStyle(.primary)
                    subtitle
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                if passage.isChapterRead {
                    Image(systemName: "checkmark.circle.fill")
                        .foregroundStyle(.tint)
                        .accessibilityLabel(strings.text("search_chapter_read"))
                }
            }
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }

    @ViewBuilder
    private var subtitle: some View {
        if let verseText = passage.verseText {
            if let loaded = verseText as? BookPassageVerseTextLoaded {
                Text("“\(loaded.text)”")
                    .font(.system(.subheadline, design: .serif))
                    .foregroundStyle(.secondary)
                    .lineLimit(2)
            } else if verseText is BookPassageVerseTextUnavailable {
                secondaryText(strings.text("search_passage_no_version"))
            }
        } else {
            secondaryText(strings.format("search_passage_chapter", Int(passage.chapterNumber), Int(passage.chapterCount)))
        }
    }

    private func secondaryText(_ text: String) -> some View {
        Text(text)
            .font(.subheadline)
            .foregroundStyle(.secondary)
    }
}

/// A reference to a chapter or verse that doesn't exist: how far the book or chapter goes.
struct BooksReferenceNoticeView: View {
    let notice: any BookReferenceNoticeModel
    let strings: BooksText

    var body: some View {
        Text(text)
            .font(.subheadline)
            .frame(maxWidth: .infinity, alignment: .leading)
            .accessibilityAddTraits(.updatesFrequently)
    }

    private var text: String {
        if let chapter = notice as? BookReferenceNoticeModelChapterNotFound {
            return strings.format(
                "search_chapter_not_found",
                chapter.bookName,
                Int(chapter.chapterCount),
                Int(chapter.chapterNumber)
            )
        }
        if let verse = notice as? BookReferenceNoticeModelVerseNotFound {
            return strings.format(
                "search_verse_not_found",
                verse.bookName,
                Int(verse.chapterNumber),
                Int(verse.verseCount),
                Int(verse.verseNumber)
            )
        }
        return ""
    }
}
