import { useEffect, useRef } from 'react'

import type { EpisodePlayerEvents, EpisodePlayerShortcutEdit } from './model'
import { pressedKey } from './playerShortcuts'

/** The keys that only change others, which come before the one being chosen. */
const MODIFIERS: ReadonlySet<string> = new Set(['Shift', 'Control', 'Alt', 'AltGraph', 'Meta', 'CapsLock', 'Fn'])

/** The keys the browser has for itself, such as F5 to reload. */
const FUNCTION_KEY = /^F\d+$/

/** The buttons under the key being changed, which keep Enter and Space for themselves. */
export const EDIT_ACTIONS = 'data-shortcut-edit-actions'

function preventDefault(event: Event) {
  event.preventDefault()
}

/*
 * Why: while a key is being changed, the next one pressed is its new key, before the dialog closes on it, a button takes
 * it or the list scrolls. Tab still reaches the buttons, Escape leaves the key as it was, Enter answers "Replace" to a
 * conflict, and a command of the browser is refused but still its own.
 */
export function useNewShortcutKey(edit: EpisodePlayerShortcutEdit | null | undefined, events: EpisodePlayerEvents) {
  const latestRef = useRef({ edit, events })
  useEffect(() => {
    latestRef.current = { edit, events }
  })
  const isEditing = edit != null
  useEffect(() => {
    if (!isEditing) return
    const onKeyDown = (event: KeyboardEvent) => {
      const { edit: current, events: player } = latestRef.current
      if (event.isComposing || event.key === 'Tab' || MODIFIERS.has(event.key)) return
      const isOnAction = event.target instanceof Element && event.target.closest(`[${EDIT_ACTIONS}]`) !== null
      if (isOnAction && (event.key === 'Enter' || event.key === ' ')) return
      event.stopImmediatePropagation()
      const isCommand = (event.ctrlKey || event.altKey) && !event.getModifierState('AltGraph')
      const isTaken = !event.metaKey && !isCommand && !FUNCTION_KEY.test(event.key)
      if (isTaken) event.preventDefault()
      if (event.repeat) return
      /*
       * Why: Firefox clicks the focused button as Space is let go, which would start another change. Only then, or a
       * key whose release never comes (a command that took the window away) would leave it to swallow a later one.
       */
      if (isTaken && event.key === ' ') window.addEventListener('keyup', preventDefault, { capture: true, once: true })
      if (event.key === 'Escape') player.handleShortcutEditCancelClick()
      else if (event.key === 'Enter' && current?.refusal === 'conflict') player.handleShortcutReplaceClick()
      else player.handleShortcutNewKeyPress(pressedKey(event))
    }
    window.addEventListener('keydown', onKeyDown, { capture: true })
    return () => {
      window.removeEventListener('keydown', onKeyDown, { capture: true })
    }
  }, [isEditing])
}
