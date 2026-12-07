import type { ListeningMessages, ListeningUnavailableKey, ReadMessages, SleepTimerOptionKey } from '@/i18n/messages'
import { bookName, type BookNames } from '@/lib/format'
import type { ListeningChapter, ListeningPlayer } from './model'

const unavailableKeys: ReadonlySet<string> = new Set<ListeningUnavailableKey>([
  'needs_connection',
  'needs_sign_in',
  'version_unavailable',
  'audio_unavailable',
  'narration_paused',
])

/** Why the chapter can't play, or null while it can. */
export function unavailableKey(status: string): ListeningUnavailableKey | null {
  return unavailableKeys.has(status) ? (status as ListeningUnavailableKey) : null
}

/*
 * Why: the way out of an unavailable chapter, the action the ViewModel takes for "unavailable_action": signing in, or
 * trying again. Another version, or next month's budget, is the only way out of the other two, so they have none.
 */
export function unavailableActionText(key: ListeningUnavailableKey, strings: ListeningMessages): string | null {
  if (key === 'needs_sign_in') return strings.signIn
  if (key === 'needs_connection' || key === 'audio_unavailable') return strings.retry
  return null
}

export function isSleepTimerOption(option: string): option is SleepTimerOptionKey {
  return option === 'off' || option === 'fifteen_minutes' || option === 'thirty_minutes' || option === 'end_of_chapter'
}

export function listeningChapterTitle(chapter: ListeningChapter, bookNames: BookNames, read: ReadMessages): string {
  return read.chapterTitle(bookName(chapter.bookId, bookNames), chapter.chapterNumber)
}

/** "Genesis 1:5", or the chapter's title before a verse plays. */
export function verseReference(
  player: ListeningPlayer,
  bookNames: BookNames,
  strings: ListeningMessages,
  read: ReadMessages,
): string {
  const { chapter, verseNumber } = player
  if (verseNumber === null || verseNumber === undefined) return listeningChapterTitle(chapter, bookNames, read)
  return strings.verseReference(bookName(chapter.bookId, bookNames), chapter.chapterNumber, verseNumber)
}

/** The mini player's second line while the chapter can play, as the other UIs word it. */
export function playbackSubtitle(player: ListeningPlayer, strings: ListeningMessages): string {
  if (player.status === 'finished') return strings.miniFinished
  // Why: a chapter moved to while paused loads only once played, so it has no length to show yet.
  if (player.verseCount === 0) return strings.miniNotLoaded
  const { dayChapterIndex, dayChapterCount } = player
  if (dayChapterIndex !== null && dayChapterIndex !== undefined && dayChapterCount) {
    return strings.miniDay(dayChapterIndex + 1, dayChapterCount, player.remainingText)
  }
  if (player.status === 'playing') return strings.miniPlaying(player.versionAbbreviation, player.remainingText)
  return strings.miniPaused(player.remainingText)
}

/** Splits a text around the word being read, so the word can be marked; null when the offsets don't fit the text. */
export function splitAtWord(
  text: string,
  start: number | null | undefined,
  end: number | null | undefined,
): readonly [string, string, string] | null {
  if (start === null || start === undefined || end === null || end === undefined) return null
  if (start < 0 || end <= start || end > text.length) return null
  return [text.slice(0, start), text.slice(start, end), text.slice(end)]
}

export function sameChapter(a: ListeningChapter, b: { bookId: string; chapterNumber: number }): boolean {
  return a.bookId === b.bookId && a.chapterNumber === b.chapterNumber
}
