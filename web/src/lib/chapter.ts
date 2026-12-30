import type { ReadMessages } from '@/i18n/messages'
import { bookName, type BookNames } from './format'

/** A chapter of a book, by its BookId name ("GEN") and number. */
export interface ChapterRef {
  readonly bookId: string
  readonly chapterNumber: number
}

/** A chapter's name, such as "Genesis 3". */
export function chapterTitle(chapter: ChapterRef, bookNames: BookNames, strings: ReadMessages): string {
  return strings.chapterTitle(bookName(chapter.bookId, bookNames), chapter.chapterNumber)
}

/** The key that tells chapters apart, also when vertical reading shows several. */
export function chapterKey(chapter: ChapterRef): string {
  return `${chapter.bookId}-${String(chapter.chapterNumber)}`
}
