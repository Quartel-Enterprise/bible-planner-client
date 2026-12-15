import type { EpisodePlayerMessages, EpisodesMessages } from '@/i18n/messages'
import type { EpisodeNext, EpisodePlayer, EpisodePlayerSheetKey } from './model'

/** How much a scene zooms across its length, and how far a panning one moves, as a share of the stage. */
const KEN_BURNS_ZOOM = 0.12
const PAN_SHIFT = 0.04

// Why: the settings root has no sheet on the web yet (nothing opens it until the watch page ships), so it isn't drawn.
const sheetKeys: ReadonlySet<string> = new Set<EpisodePlayerSheetKey>(['subtitles', 'audio_language', 'speed', 'sleep_timer'])

export function isSheetKey(key: string | null | undefined): key is EpisodePlayerSheetKey {
  return typeof key === 'string' && sheetKeys.has(key)
}

/** "12:05", in whole minutes and seconds as the other players show them, past an hour too. */
export function clock(seconds: number): string {
  const total = Math.floor(Math.max(seconds, 0))
  return `${String(Math.floor(total / 60))}:${String(total % 60).padStart(2, '0')}`
}

/** "Genesis 1–2", or "Genesis 1" for an episode of one chapter; null for one that covers none. */
export function chaptersText(
  bookName: string,
  first: number | null | undefined,
  last: number | null | undefined,
  strings: EpisodePlayerMessages,
): string | null {
  if (first == null || last == null) return null
  return first === last ? strings.chapter(bookName, first) : strings.chapters(bookName, first, last)
}

/** "Genesis 1–2 · Episode 3 of 12", or only the episode for an introduction that covers no chapter. */
export function headingDetails(player: EpisodePlayer, strings: EpisodePlayerMessages): string {
  const episode =
    player.episodeCount == null
      ? strings.episode(player.episodeNumber)
      : strings.episodeOf(player.episodeNumber, player.episodeCount)
  const chapters = chaptersText(player.bookName, player.firstChapter, player.lastChapter, strings)
  return chapters ? `${chapters} · ${episode}` : episode
}

/** "Genesis 1–2 · 18 min", what the next episode covers. */
export function nextDetails(
  next: EpisodeNext,
  bookName: string,
  strings: EpisodePlayerMessages,
  episodes: EpisodesMessages,
): string {
  const duration = episodes.durationMinutes(next.durationMinutes)
  const chapters = chaptersText(bookName, next.firstChapter, next.lastChapter, strings)
  return chapters ? `${chapters} · ${duration}` : duration
}

/** What the card over the ended stage says above the next episode's title. */
export function nextKicker(
  next: EpisodeNext,
  countdownSeconds: number | null | undefined,
  strings: EpisodePlayerMessages,
): string {
  if (next.isLocked) return strings.nextPro(next.number)
  if (countdownSeconds != null) return strings.nextCountdown(next.number, countdownSeconds)
  return strings.episode(next.number)
}

/** Whether the episode can move by 15 seconds: not while it loads nor after a failure, which have no position yet. */
export function canSkip(status: string): boolean {
  return status !== 'failed' && status !== 'loading'
}

/** Loading before the first frame, a failure and the end of the episode cover the stage with a card of their own. */
export function isShowingStatusOverlay(player: EpisodePlayer): boolean {
  if (player.status === 'failed' || player.status === 'ended') return true
  return player.status === 'loading' && player.frame == null
}

/** The slow zoom or pan of a scene at its progress, as a CSS transform. */
export function sceneTransform(motion: string, progress: number): string {
  if (motion === 'pan') {
    const shift = PAN_SHIFT * (2 * progress - 1) * 100
    return `scale(${String(1 + KEN_BURNS_ZOOM)}) translateX(${String(shift)}%)`
  }
  const zoom = motion === 'zoom_out' ? 1 + KEN_BURNS_ZOOM * (1 - progress) : 1 + KEN_BURNS_ZOOM * progress
  return `scale(${String(zoom)})`
}
