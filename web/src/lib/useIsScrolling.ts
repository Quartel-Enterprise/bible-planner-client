import { useSyncExternalStore } from 'react'

/** How long after the last movement a scroll counts as over. */
const SETTLE_MS = 150

const listeners = new Set<() => void>()
let isScrolling = false
let settling: ReturnType<typeof setTimeout> | undefined

function change(next: boolean) {
  if (isScrolling === next) return
  isScrolling = next
  for (const listener of listeners) listener()
}

function onScroll() {
  clearTimeout(settling)
  settling = setTimeout(() => {
    change(false)
  }, SETTLE_MS)
  change(true)
}

// Why: one listener for the page, however many ask. It captures, since the scroll of a panel doesn't bubble.
const options = { capture: true, passive: true }

function subscribe(listener: () => void) {
  if (listeners.size === 0) document.addEventListener('scroll', onScroll, options)
  listeners.add(listener)
  return () => {
    listeners.delete(listener)
    if (listeners.size > 0) return
    document.removeEventListener('scroll', onScroll, options)
    clearTimeout(settling)
    isScrolling = false
  }
}

const subscribeToNothing = () => () => undefined

/** Whether the page, or a panel of it, is being scrolled. Always false while it isn't enabled. */
export function useIsScrolling(isEnabled = true): boolean {
  return useSyncExternalStore(isEnabled ? subscribe : subscribeToNothing, () => isEnabled && isScrolling)
}
