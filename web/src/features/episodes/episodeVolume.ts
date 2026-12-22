import { useSyncExternalStore } from 'react'

import type { EpisodePlayerEvents } from './model'

/** The watch page's own volume: percent goes from 0 to 100 and stays while it is muted. */
export interface EpisodeVolume {
  readonly percent: number
  readonly isMuted: boolean
}

/** How much a press of an arrow changes the volume, on the slider and on the video. */
export const VOLUME_STEP = 5

const STORAGE_KEY = 'bible-planner-episode-volume'

const defaultVolume: EpisodeVolume = { percent: 100, isMuted: false }

/** What unmuting goes back to when the volume was dragged down to 0, so the button always brings the sound back. */
const UNMUTED_PERCENT = 50

export function readStoredVolume(): EpisodeVolume {
  try {
    const parsed: unknown = JSON.parse(localStorage.getItem(STORAGE_KEY) ?? 'null')
    if (typeof parsed !== 'object' || parsed === null) return defaultVolume
    const { percent, isMuted } = parsed as Partial<Record<keyof EpisodeVolume, unknown>>
    const isInRange = typeof percent === 'number' && percent >= 0 && percent <= 100
    return { percent: isInRange ? percent : defaultVolume.percent, isMuted: isMuted === true }
  } catch {
    return defaultVolume
  }
}

/** The volume the slider was moved to: at 0 it is muted, and any other one brings the sound back. */
export function volumeAt(percent: number): EpisodeVolume {
  return { percent, isMuted: percent === 0 }
}

export function withMuteToggled({ percent, isMuted }: EpisodeVolume): EpisodeVolume {
  if (!isMuted) return { percent, isMuted: true }
  return { percent: percent > 0 ? percent : UNMUTED_PERCENT, isMuted: false }
}

/*
 * Why: the audio plays on past the watch page (the mini player), so the volume belongs to the page rather than to a
 * screen: the slider and the M key set it here, and RootEpisodeMiniPlayer hands it to the shared player.
 */
let current = readStoredVolume()
const listeners = new Set<() => void>()

export function getEpisodeVolume(): EpisodeVolume {
  return current
}

export function saveEpisodeVolume(volume: EpisodeVolume) {
  current = volume
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(volume))
  } catch {
    // Why: storage blocked (a private window, site data off) only costs the next visit its volume.
  }
  for (const listener of listeners) listener()
}

/** Calls `onChange` on each change of the volume, until the returned function is called. */
export function subscribeEpisodeVolume(onChange: () => void): () => void {
  listeners.add(onChange)
  return () => {
    listeners.delete(onChange)
  }
}

export function useEpisodeVolume(): EpisodeVolume {
  return useSyncExternalStore(subscribeEpisodeVolume, getEpisodeVolume)
}

/** Whether the browser lets a page set its volume: Safari on the iPhone and iPad leaves it to the device's buttons. */
export function canSetVolume(): boolean {
  const audio = document.createElement('audio')
  audio.volume = 0.5
  return audio.volume === 0.5
}

/** What the mute button and the M key do. */
export function toggleEpisodeMute(events: EpisodePlayerEvents) {
  const next = withMuteToggled(getEpisodeVolume())
  saveEpisodeVolume(next)
  events.handleMuteToggle(next.isMuted)
}
