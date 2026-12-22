import { useEffect, useRef } from 'react'

import type { EpisodePlayerShortcutKey } from '@/i18n/messages'
import { isInDialog } from '@/lib/isInDialog'
import { getEpisodeVolume, saveEpisodeVolume, toggleEpisodeMute, VOLUME_STEP, volumeAt } from './episodeVolume'
import { exitFullScreen } from './fullScreen'
import type { EpisodePlayer, EpisodePlayerEvents, EpisodePlayerShortcut } from './model'
import { canSkip } from './playerFormat'
import { isKeyOwned, pressedKey } from './playerShortcuts'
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
  readonly actions: StageActions
}

/*
 * Why: the keys work anywhere on the page but where a control already uses them, and leave everything to an open dialog
 * and to a screen pushed over the player. Each does what its button does: the shared player does it, except for what
 * belongs to the page (the full screen, the mini player, the volume), which it only hears of.
 */
export function usePlayerShortcuts(current: Shortcuts) {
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
      const { player, shortcuts, events, actions } = currentRef.current
      if (player === null || event.defaultPrevented || isInDialog(event.target)) return
      const key = pressedKey(event)
      const target = event.target instanceof Element ? event.target : null
      const pressed = key === null ? undefined : shortcuts.find(({ keys }) => keys.includes(key))
      if (key === null || pressed === undefined || isKeyOwned(key, target)) return
      const { shortcut, skippedSeconds } = pressed
      if (SEEKS.has(shortcut) && !canSkip(player.status)) return
      const isVolume = shortcut === 'volume_up' || shortcut === 'volume_down'
      // Why: off the video, Up and Down scroll the page.
      if (isVolume && !actions.fullScreen.isFullScreen && target?.closest(STAGE) == null) return
      event.preventDefault()
      if (skippedSeconds != null) actions.skipFeedback.show(skippedSeconds)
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
      if (shortcut === 'full_screen') actions.fullScreen.toggle()
      if (shortcut === 'mute') toggleEpisodeMute(events)
      // Why: the transcript stands beside the stage, and the mini player over the other screens, not in the full screen.
      if (shortcut === 'transcript' || shortcut === 'minimize') exitFullScreen()
      if (shortcut === 'minimize') actions.onMinimize()
    }
    // Why: the volume counts once it is let go, as the slider's does.
    const onKeyUp = (event: KeyboardEvent) => {
      if (!isVolumeChanged || event.key !== volumeKey) return
      isVolumeChanged = false
      currentRef.current.events.handleVolumeChange(getEpisodeVolume().percent)
    }
    window.addEventListener('keydown', onKeyDown)
    window.addEventListener('keyup', onKeyUp)
    return () => {
      window.removeEventListener('keydown', onKeyDown)
      window.removeEventListener('keyup', onKeyUp)
    }
  }, [isActive])
}
