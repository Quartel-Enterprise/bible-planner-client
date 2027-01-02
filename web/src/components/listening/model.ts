/*
 * The shapes of the shared library's listening types that the screens read (ListeningJsTypes.kt), so the components
 * take plain objects in tests and the real classes in the app.
 */

import type { ChapterRef } from '@/lib/chapter'

export type ListeningChapter = ChapterRef

export interface ListeningPlayer {
  readonly chapter: ListeningChapter
  readonly verseNumber: number | null | undefined
  readonly verseText: string | null | undefined
  /** What the word being read belongs to: "chapter_book", "chapter_number", "heading" or "verse". */
  readonly wordTarget: string | null | undefined
  /** The word's UTF-16 offsets in its heading's or verse's text. */
  readonly wordStart: number | null | undefined
  readonly wordEnd: number | null | undefined
  readonly hasWordTimings: boolean
  readonly verseIndex: number
  readonly verseCount: number
  /** The ListeningStatusModel in lower case ("playing", "needs_sign_in"). */
  readonly status: string
  /** Whether the keys can skip: there is a position to move from. */
  readonly canSkip: boolean
  /** From 0 to 1. */
  readonly progress: number
  readonly elapsedText: string
  readonly remainingText: string
  readonly totalText: string
  readonly bibleVersionId: string
  readonly versionAbbreviation: string
  /** Where the chapter stands in today's reading, null outside it. */
  readonly dayChapterCount: number | null | undefined
  readonly dayChapterIndex: number | null | undefined
  readonly lockedChapter: ListeningChapter | null | undefined
}

/** The mini player's controls, as the presenters' handleMiniPlayerEvent reads them. */
export type MiniPlayerEventKey = 'open' | 'play_pause' | 'next_verse' | 'close' | 'unavailable_action' | 'unlock_next'
