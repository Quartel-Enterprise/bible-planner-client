import { INTRODUCTION, type EpisodesMessages } from '@/i18n/messages'
import type { EpisodeBook, EpisodePart, EpisodeRow, EpisodesContinue } from './model'

/** "Continue · Ep. 3", "Start · Ep. 1" or "Listen again", by the kind the ViewModel picked. */
export function continueLabel(kind: string, episodeNumber: number, strings: EpisodesMessages): string {
  if (kind === 'listen_again') return strings.listenAgain
  if (kind === 'start') return strings.startEpisode(episodeNumber)
  return strings.continueEpisode(episodeNumber)
}

/** The first card's title, by why the ViewModel picked its episode. */
export function suggestionTitle(episode: EpisodesContinue, strings: EpisodesMessages): string {
  switch (episode.reason) {
    case 'start':
      return strings.startHere
    case 'reading_plan':
      return strings.forYourReading(episode.bookName)
    case 'up_next':
      return strings.upNext
    case 'listen_again':
      return strings.listenAgainTitle
    default:
      return strings.continueListening
  }
}

/** The card's book; every introduction has the same title, so the book says it is one. */
export function suggestionBook(episode: EpisodesContinue, strings: EpisodesMessages): string {
  return episode.episodeNumber === INTRODUCTION ? `${episode.bookName} · ${strings.partIntroduction}` : episode.bookName
}

/** "Start · Free · 4 min" for a free episode not started, else the continue button's label. */
export function suggestionAction(episode: EpisodesContinue, strings: EpisodesMessages): string {
  if (episode.isFree && episode.kind === 'start') return strings.startFree(episode.durationMinutes)
  return continueLabel(episode.kind, episode.episodeNumber, strings)
}

/** What a series nobody started has and costs, or how much of a started one was heard. */
export function bookDetails(book: EpisodeBook, strings: EpisodesMessages): string {
  const count = strings.episodesCount(book.episodeCount)
  switch (book.unstartedAccess) {
    case 'free_introduction':
      return `${count} · ${strings.freeIntroduction}`
    case 'pro':
      return `${count} · ${strings.pro}`
    case 'included':
      return count
    default:
      return strings.progress(book.listenedCount, book.episodeCount, book.percent)
  }
}

/** The part's title: the introduction, the server's name for it, or its episodes' range in the other languages. */
export function partTitle(part: EpisodePart, strings: EpisodesMessages): string {
  if (part.titleKind === 'introduction') return strings.partIntroduction
  if (part.titleKind === 'range' && part.firstEpisode != null && part.lastEpisode != null) {
    return strings.partRange(part.firstEpisode, part.lastEpisode)
  }
  return part.title ?? ''
}

/** "Chapters 1–3 · 12 min", or the duration alone for an episode that covers no chapter. */
export function rowMeta(row: EpisodeRow, strings: EpisodesMessages): string {
  const duration = strings.durationMinutes(row.durationMinutes)
  const first = row.firstChapter
  const last = row.lastChapter
  if (first == null || last == null) return duration
  const chapters = first === last ? strings.chapter(first) : strings.chaptersRange(first, last)
  return `${chapters} · ${duration}`
}

/** What the tile and the trailing icon show, for a screen reader: Pro, listened, playing or paused. */
export function rowStateText(row: EpisodeRow, strings: EpisodesMessages): string {
  return [
    row.isLocked && strings.statePro,
    row.isFinished && strings.stateListened,
    row.playback === 'playing' && strings.statePlaying,
    row.playback === 'paused' && strings.statePaused,
  ]
    .filter((text) => typeof text === 'string')
    .join(', ')
}
