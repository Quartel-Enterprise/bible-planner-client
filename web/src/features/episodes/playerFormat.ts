import type { EpisodePlayerMessages, EpisodesMessages } from '@/i18n/messages'
import type { EpisodeNext, EpisodePlayer, EpisodePlayerSheetKey, EpisodeScene } from './model'

/** How long the controls stay on the playing stage after the pointer last moved or the stage was tapped. */
export const CONTROLS_HIDE_MS = 3000

/** Below the tablet layout: the stage runs edge to edge and the gear's sheets rise from the bottom as a drawer. */
export const PHONE_WIDTH_QUERY = '(max-width: 767px)'

/** A phone on its side, as in the full screen: wider than the tablet layout starts, but no taller than a phone is wide. */
export const PHONE_LANDSCAPE_QUERY = '(pointer: coarse) and (max-height: 500px)'

/** How long a click waits for a second one, which skips or goes full screen, before it plays or pauses. */
export const DOUBLE_CLICK_MS = 250

/** How much a scene zooms across its length, and how far a panning one moves, as a share of the stage. */
const KEN_BURNS_ZOOM = 0.12
const PAN_SHIFT = 0.04

const sheetKeys: ReadonlySet<string> = new Set<EpisodePlayerSheetKey>([
  'settings',
  'audio_language',
  'speed',
  'sleep_timer',
  'shortcuts',
])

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

/** The episode's length in whole minutes, rounded up as the series lists it; the row's, once the series loaded. */
export function episodeMinutes(player: EpisodePlayer): number {
  const row = player.episodes.find((episode) => episode.number === player.episodeNumber)
  return row?.durationMinutes ?? Math.ceil(player.durationSeconds / 60)
}

/** "Genesis 1–2 · Episode 1 of 16 · 14 min", the line under the watch page's title. */
export function watchDetails(player: EpisodePlayer, strings: EpisodePlayerMessages, episodes: EpisodesMessages): string {
  const minutes = episodeMinutes(player)
  // Why: before the series or the audio say how long it is, the line leaves the length out rather than say 0 min.
  if (minutes <= 0) return headingDetails(player, strings)
  return `${headingDetails(player, strings)} · ${episodes.durationMinutes(minutes)}`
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

/** The name of a small player's one button, whose icon is PlaybackActionIcon. */
export function playbackActionLabel(
  status: string,
  strings: Pick<EpisodePlayerMessages, 'play' | 'pause' | 'retry' | 'listenAgain'>,
): string {
  switch (status) {
    case 'playing':
      return strings.pause
    case 'failed':
      return strings.retry
    case 'ended':
      return strings.listenAgain
    default:
      return strings.play
  }
}

/** Whether the episode can move by 10 seconds: not while it loads nor after a failure, which have no position yet. */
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

/** A scene's identity: its picture without the grant and when it starts, so a renewed grant keeps its image. */
export function sceneKey(scene: EpisodeScene): string {
  return `${scene.imageCacheKey}@${String(scene.fromSeconds)}`
}
