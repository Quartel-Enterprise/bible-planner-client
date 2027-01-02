import Shared
import SwiftUI

/// A chapter of the text, by book and number: vertical reading shows several chapters on one screen.
struct ReadChapterKey: Hashable {
    let bookId: BookId
    let chapterNumber: Int32

    init(bookId: BookId, chapterNumber: Int32) {
        self.bookId = bookId
        self.chapterNumber = chapterNumber
    }

    init(_ chapter: ReadChapterUiModel) {
        self.init(chapter.chapter)
    }

    init(_ chapter: ChapterRef) {
        self.init(bookId: chapter.bookId, chapterNumber: chapter.chapterNumber)
    }

    static func == (lhs: ReadChapterKey, rhs: ReadChapterKey) -> Bool {
        lhs.bookId.name == rhs.bookId.name && lhs.chapterNumber == rhs.chapterNumber
    }

    func hash(into hasher: inout Hasher) {
        hasher.combine(bookId.name)
        hasher.combine(chapterNumber)
    }
}
