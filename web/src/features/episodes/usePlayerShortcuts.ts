import { useEffect, useRef } from 'react'

import type { EpisodePlayerShortcutKey } from '@/i18n/messages'
import { isInDialog } from '@/lib/isInDialog'
import { elementOf, isKeyOwned, pressedKey } from '@/lib/playerKeys'
import { getEpisodeVolume, saveEpisodeVolume, toggleEpisodeMute, VOLUME_STEP, volumeAt } from './episodeVolume'
import { exitFullScreen } from './fullScreen'
import type { EpisodePlayer, EpisodePlayerEvents, EpisodePlayerShortcut } from './model'
import { canSkip } from './playerFormat'
import type { StageActions } from './stageActions'

/** The keys that move the episode, which wait for a position as the skip buttons do. */
const SEEKS: ReadonlySet<string> = new Set<EpisodePlayerShortcutKey>([
  'skip_backward_short',
  'skip_forward_short',
  'skip_backward',
  'skip_forward',
  'seek_to_start',
  'seek_to_end',
  'seek_to_percent',
])

/** The stage, which a click on the video focuses. */
const STAGE = '[data-episode-stage]'

/** Whether the key changed the volume: past an end it stays, and a muted one keeps the volume M goes back to. */
function changeVolume(shortcut: string): boolean {
  const { percent, isMuted } = getEpisodeVolume()
  const heard = isMuted ? 0 : percent
  const step = shortcut === 'volume_up' ? VOLUME_STEP : -VOLUME_STEP
  const changed = Math.min(Math.max(heard + step, 0), 100)
  if (changed === heard) return false
  saveEpisodeVolume(volumeAt(changed))
  return true
}

interface Shortcuts {
  /** null while the keys aren't the player's: it isn't on top, or one of its sheets is open. */
  readonly player: EpisodePlayer | null
  /** The shortcuts that work in the layout on screen. */
  readonly shortcuts: readonly EpisodePlayerShortcut[]
  readonly events: EpisodePlayerEvents
  /** null in the Picture-in-Picture window, which is all stage and has none of the page's. */
  readonly actions: StageActions | null
  /** Shows the seconds a key skipped over the position bar. */
  readonly onSkip: (seconds: number) => void
}

/*
 * Why: the keys work anywhere on the page but where a control already uses them, and leave everything to an open dialog
 * and to a screen pushed over the player. Each does what its button does: the shared player does it, except for what
 * belongs to the page (the full screen, the mini player, the volume), which it only hears of. A Picture-in-Picture
 * window, the source of its own keys, has no dialog over it.
 */
export function usePlayerShortcuts(current: Shortcuts, source: Window = window) {
  const currentRef = useRef(current)
  useEffect(() => {
    currentRef.current = current
  })
  const isActive = current.player !== null
  useEffect(() => {
    if (!isActive) return
    let isVolumeChanged = false
    let volumeKey: string | null = null
    const onKeyDown = (event: KeyboardEvent) => {
      const { player, shortcuts, events, actions, onSkip } = currentRef.current
      if (player === null || event.defaultPrevented || (source === window && isInDialog(event.target))) return
      const key = pressedKey(event)
      const target = elementOf(event.target)
      const pressed = key === null ? undefined : shortcuts.find(({ keys }) => keys.includes(key))
      if (key === null || pressed === undefined || isKeyOwned(key, target)) return
      const { shortcut, skippedSeconds } = pressed
      if (SEEKS.has(shortcut) && !canSkip(player.status)) {
        // Why: a skip with nowhere to go is taken all the same, or the position slider in focus would step instead.
        if (skippedSeconds != null) event.preventDefault()
        return
      }
      const isVolume = shortcut === 'volume_up' || shortcut === 'volume_down'
      // Why: off the video, Up and Down scroll the page.
      if (isVolume && actions !== null && !actions.fullScreen.isFullScreen && target?.closest(STAGE) == null) return
      event.preventDefault()
      if (skippedSeconds != null) onSkip(skippedSeconds)
      if (shortcut === 'seek_to_percent') {
        if (!event.repeat) events.handleShortcutPercentPress(Number(key) * 10)
        return
      }
      if (isVolume) {
        volumeKey = event.key
        if (changeVolume(shortcut)) isVolumeChanged = true
      }
      events.handleShortcutPress(shortcut, event.repeat)
      if (event.repeat) return
      if (shortcut === 'full_screen') actions?.fullScreen.toggle()
      if (shortcut === 'mute') toggleEpisodeMute(events)
      // Why: the transcript stands beside the stage, and the mini player over the other screens, not in the full screen.
      if (shortcut === 'transcript' || shortcut === 'minimize') exitFullScreen()
      if (shortcut === 'minimize') actions?.onMinimize()
    }
    // Why: the volume counts once it is let go, as the slider's does.
    const onKeyUp = (event: KeyboardEvent) => {
      if (!isVolumeChanged || event.key !== volumeKey) return
      isVolumeChanged = false
      currentRef.current.events.handleVolumeChange(getEpisodeVolume().percent)
    }
    source.addEventListener('keydown', onKeyDown)
    source.addEventListener('keyup', onKeyUp)
    return () => {
      source.removeEventListener('keydown', onKeyDown)
      source.removeEventListener('keyup', onKeyUp)
    }
  }, [isActive, source])
}
