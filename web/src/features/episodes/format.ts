import type { EpisodesMessages } from '@/i18n/messages'
import type { EpisodePart, EpisodeRow } from './model'

/** "Continue · Ep. 3", "Start · Ep. 1" or "Listen again", by the kind the ViewModel picked. */
export function continueLabel(kind: string, episodeNumber: number, strings: EpisodesMessages): string {
  if (kind === 'listen_again') return strings.listenAgain
  if (kind === 'start') return strings.startEpisode(episodeNumber)
  return strings.continueEpisode(episodeNumber)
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
