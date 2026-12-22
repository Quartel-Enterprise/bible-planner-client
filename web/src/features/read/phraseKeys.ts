import { chapterKey } from './format'
import type { ReadChapter, ReadPhraseSelection } from './model'
import type { VersePoint } from './versePosition'

interface Word {
  readonly verseNumber: number
  readonly start: number
}

/** What a key asks for: to open a phrase at a word, or to move one of its ends to a word. */
export type PhraseKeyMove =
  | { readonly kind: 'open'; readonly point: VersePoint }
  | { readonly kind: 'move'; readonly isStart: boolean; readonly point: VersePoint }

// Why: only to find the next word to point at; the ViewModel decides where that word starts and ends.
const wordPattern = /[\p{L}\p{N}][\p{L}\p{N}\p{M}'’-]*/gu

function wordsOf(chapter: ReadChapter): Word[] {
  return chapter.verses.flatMap((verse) =>
    [...verse.text.matchAll(wordPattern)].map((match) => ({ verseNumber: verse.number, start: match.index })),
  )
}

function isBefore(word: Word, verseNumber: number, offset: number): boolean {
  return word.verseNumber < verseNumber || (word.verseNumber === verseNumber && word.start < offset)
}

/**
 * What Shift with an arrow does on a focused verse: with no phrase in its chapter it opens one at the verse's first word
 * (its last going back); then it moves the phrase's end by a word, or its start when isStart. null when there is no word
 * to go to, or when the phrase already is that one word.
 */
export function phraseKeyMove(
  chapter: ReadChapter,
  verseNumber: number,
  selection: ReadPhraseSelection | null | undefined,
  { isStart, isForward }: { isStart: boolean; isForward: boolean },
): PhraseKeyMove | null {
  const words = wordsOf(chapter)
  const pointAt = (word: Word, offset: number): VersePoint => ({
    bookId: chapter.bookId,
    chapterNumber: chapter.chapterNumber,
    verseNumber: word.verseNumber,
    offset,
  })
  if (!selection || chapterKey(selection) !== chapterKey(chapter)) {
    const word = words.filter((candidate) => candidate.verseNumber === verseNumber).at(isForward ? 0 : -1)
    return word ? { kind: 'open', point: pointAt(word, word.start) } : null
  }
  const first = words.findIndex((word) => !isBefore(word, selection.startVerseNumber, selection.startOffset))
  const last = words.filter((word) => isBefore(word, selection.endVerseNumber, selection.endOffset)).length - 1
  const target = (isStart ? first : last) + (isForward ? 1 : -1)
  const word = words[target]
  if (!word || (isStart ? target > last : target < first)) return null
  // Why: an end is exclusive, so it has to pass the word's first letter to take the word.
  return { kind: 'move', isStart, point: pointAt(word, isStart ? word.start : word.start + 1) }
}

/** The selected phrase's words, its verses joined by a space; null while no phrase is selected. */
export function phraseQuote(chapters: readonly ReadChapter[]): string | null {
  const parts = chapters.flatMap((chapter) =>
    chapter.verses.flatMap(({ text, selectedPhrase }) =>
      selectedPhrase ? [text.slice(selectedPhrase.start, selectedPhrase.end)] : [],
    ),
  )
  return parts.length === 0 ? null : parts.join(' ')
}
