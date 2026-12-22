import { useEffect, useRef } from 'react'

import type { EpisodePlayerShortcutKey } from '@/i18n/messages'
import { isInDialog } from '@/lib/isInDialog'
import { getEpisodeVolume, setEpisodeVolume, toggleEpisodeMute, VOLUME_STEP, volumeAt } from './episodeVolume'
import { exitFullScreen } from './fullScreen'
import type { EpisodePlayer, EpisodePlayerEvents, EpisodePlayerShortcut } from './model'
import { canSkip } from './playerFormat'
import { isKeyOwned, pressedKey } from './playerShortcuts'
import type { StageActions } from './stageActions'

/** The keys that move the episode, which wait for a position as the skip buttons do, and what they show on the stage. */
const SKIPS: Partial<Record<EpisodePlayerShortcutKey, number>> = {
  skip_backward_short: -5,
  skip_forward_short: 5,
  skip_backward: -10,
  skip_forward: 10,
}
const SEEKS: ReadonlySet<string> = new Set<EpisodePlayerShortcutKey>([
  ...(Object.keys(SKIPS) as EpisodePlayerShortcutKey[]),
  'seek_to_start',
  'seek_to_end',
  'seek_to_percent',
])

/** The stage, which a click on the video focuses. */
const STAGE = '[data-episode-stage]'

function changeVolume(shortcut: string) {
  const { percent, isMuted } = getEpisodeVolume()
  const step = shortcut === 'volume_up' ? VOLUME_STEP : -VOLUME_STEP
  setEpisodeVolume(volumeAt(Math.min(Math.max((isMuted ? 0 : percent) + step, 0), 100)))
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
    const onKeyDown = (event: KeyboardEvent) => {
      const { player, shortcuts, events, actions } = currentRef.current
      if (player === null || event.defaultPrevented || isInDialog(event.target)) return
      const key = pressedKey(event)
      const target = event.target instanceof Element ? event.target : null
      const shortcut = key === null ? undefined : shortcuts.find(({ keys }) => keys.includes(key))?.shortcut
      if (key === null || shortcut === undefined || isKeyOwned(key, target)) return
      if (SEEKS.has(shortcut) && !canSkip(player.status)) return
      const isVolume = shortcut === 'volume_up' || shortcut === 'volume_down'
      // Why: off the video, Up and Down scroll the page.
      if (isVolume && !actions.fullScreen.isFullScreen && target?.closest(STAGE) == null) return
      event.preventDefault()
      const skipped = SKIPS[shortcut as EpisodePlayerShortcutKey]
      if (skipped !== undefined) actions.skipFeedback.show(skipped)
      if (shortcut === 'seek_to_percent') {
        if (!event.repeat) events.handleShortcutPercentPress(Number(key) * 10)
        return
      }
      if (isVolume) {
        isVolumeChanged = true
        changeVolume(shortcut)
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
    const onKeyUp = () => {
      if (!isVolumeChanged) return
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
