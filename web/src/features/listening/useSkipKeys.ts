import { useEffect, useRef, type RefObject } from 'react'

import { elementOf, isKeyOwned, pressedKey } from '@/lib/playerKeys'
import { useSkipRun, type SkipRun } from '@/lib/useSkipRun'
import type { ListeningPlayerEvents, ListeningPlayerState } from './model'

/*
 * Why: the episode player's keys skip in the chapter's player too. They work anywhere in the sheet but where a control
 * uses them itself, and not in a dialog opened over it, which holds the focus. content is what the sheet shows; the
 * focus starts on the dialog around it.
 */
export function useSkipKeys(
  content: RefObject<HTMLElement | null>,
  state: ListeningPlayerState | null,
  events: ListeningPlayerEvents,
): SkipRun | null {
  const { run, show } = useSkipRun()
  const current = useRef({ state, events })
  useEffect(() => {
    current.current = { state, events }
  })
  useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => {
      const { state, events } = current.current
      const target = elementOf(event.target)
      const key = pressedKey(event)
      const skip = state?.skipKeys.find((skipKey) => skipKey.key === key)
      if (key === null || skip === undefined || event.defaultPrevented || isKeyOwned(key, target)) return
      if (content.current?.closest('[role="dialog"]')?.contains(target) !== true) return
      // Why: taken with nowhere to skip to as well, or the position slider in focus would step instead.
      event.preventDefault()
      if (state?.player?.canSkip !== true) return
      show(skip.seconds)
      events.handleSkipBy(skip.seconds, event.repeat)
    }
    window.addEventListener('keydown', onKeyDown)
    return () => {
      window.removeEventListener('keydown', onKeyDown)
    }
  }, [content, show])
  return run
}
