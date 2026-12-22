import { useEffect } from 'react'

/** The Keyboard API, which Chrome and Edge have and TypeScript's DOM types don't. */
interface KeyboardLock {
  lock?: (keys: string[]) => Promise<void>
  unlock?: () => void
}

/*
 * Why: in the full screen the browser takes Escape to leave it before the page hears it, so an open panel would stay.
 * While one is open the page asks for the key, where the browser gives it, and the panel closes first.
 */
export function useEscapeForPanel(isPanelInFullScreen: boolean) {
  useEffect(() => {
    if (!isPanelInFullScreen) return
    const { keyboard } = navigator as Navigator & { keyboard?: KeyboardLock }
    keyboard?.lock?.(['Escape']).catch(() => undefined)
    return () => {
      keyboard?.unlock?.()
    }
  }, [isPanelInFullScreen])
}
