import { useEffect, useRef } from 'react'

import { isInDialog } from '@/lib/isInDialog'

/** Where Space keeps its own meaning (pressing a button, typing), so it doesn't play or pause. */
const SPACE_OWNERS = 'input, textarea, select, button, a[href], [role="button"], [role="option"], [role="switch"], [role="radio"], [role="tab"], [contenteditable="true"]'

/** Where the arrow keys keep their own meaning (the position slider, a list's focus, a segmented switch). */
const ARROW_OWNERS = 'input, textarea, select, [role="option"], [role="radio"], [role="slider"], [role="tab"], [contenteditable="true"]'

/**
 * Where a letter is typed rather than a command. Why: the position slider, a range input, keeps the focus after a drag
 * and takes no letters, so the letters still work from it.
 */
const TYPING_OWNERS = 'input:not([type="range"]), textarea, select, [contenteditable="true"]'

/** What the keys do. A letter left out does nothing, as where what it opens can't be seen. */
export interface PlayerCommands {
  readonly onPlayPause: () => void
  readonly onSkipBackward: () => void
  readonly onSkipForward: () => void
  readonly letters: Readonly<Partial<Record<'f' | 'c' | 'm' | 't' | 'r' | 'i', () => void>>>
}

// Why: not instanceof, which is false for the elements of a Picture-in-Picture window, made by its own Element.
function elementOf(target: EventTarget | null): Element | null {
  return target && 'closest' in target ? (target as Element) : null
}

/*
 * Why: Space plays or pauses and the arrows skip 10 seconds anywhere on the page but where a control already uses those
 * keys; the letters do what the stage's buttons and menu show them for. An open dialog keeps its own keys (Escape
 * closes a sheet), and so does a screen pushed over the player; a Picture-in-Picture window, the source of its own keys,
 * has none of either. The arrows wait for a position, as the skip buttons do, so loading or a failure never seeks.
 */
export function usePlayerShortcuts(
  isActive: boolean,
  isSkippable: boolean,
  commands: PlayerCommands,
  source: Window = window,
) {
  const commandsRef = useRef(commands)
  useEffect(() => {
    commandsRef.current = commands
  })
  useEffect(() => {
    if (!isActive) return
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.defaultPrevented || event.altKey || event.ctrlKey || event.metaKey) return
      if (source === window && isInDialog(event.target)) return
      const target = elementOf(event.target)
      const latest = commandsRef.current
      const isTyping = target?.closest(TYPING_OWNERS) != null
      if (event.key === ' ' && !target?.closest(SPACE_OWNERS)) {
        event.preventDefault()
        // Why: a held Space repeats its keydown, which would play and pause over and over.
        if (!event.repeat) latest.onPlayPause()
      } else if (event.key === 'ArrowLeft' && isSkippable && !target?.closest(ARROW_OWNERS)) {
        event.preventDefault()
        latest.onSkipBackward()
      } else if (event.key === 'ArrowRight' && isSkippable && !target?.closest(ARROW_OWNERS)) {
        event.preventDefault()
        latest.onSkipForward()
      } else if (!isTyping && !event.repeat) {
        const command = Object.entries(latest.letters).find(([letter]) => letter === event.key.toLowerCase())?.[1]
        if (command === undefined) return
        event.preventDefault()
        command()
      }
    }
    source.addEventListener('keydown', onKeyDown)
    return () => {
      source.removeEventListener('keydown', onKeyDown)
    }
  }, [isActive, isSkippable, source])
}
