import Shared
import SwiftUI

/// The text of the search both the Books and the Episodes tabs offer, in the in-app language.
struct SearchText: Equatable, LocalizedStringTable {
    static let table = "Search"

    let localization: NativeLocalization

    /// "Showing <name> · you typed “<typed>”", with the name in bold.
    func searchShowing(name: String, typed: String) -> AttributedString {
        var text = AttributedString(format("search_showing", name, typed))
        if let range = text.range(of: name) {
            text[range].font = .subheadline.bold()
        }
        return text
    }

    /// How far the book or chapter of a reference to one that doesn't exist goes.
    func referenceNotice(_ notice: any BookReferenceNoticeModel) -> String {
        if let chapter = notice as? BookReferenceNoticeModelChapterNotFound {
            return format(
                "search_chapter_not_found",
                chapter.bookName,
                Int(chapter.chapterCount),
                Int(chapter.chapterNumber)
            )
        }
        if let verse = notice as? BookReferenceNoticeModelVerseNotFound {
            return format(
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

/// A reference to a chapter or verse that doesn't exist: how far the book or chapter goes.
struct SearchReferenceNoticeView: View {
    let notice: any BookReferenceNoticeModel
    let strings: SearchText

    var body: some View {
        Text(strings.referenceNotice(notice))
            .font(.subheadline)
            .frame(maxWidth: .infinity, alignment: .leading)
            .accessibilityAddTraits(.updatesFrequently)
    }
}
