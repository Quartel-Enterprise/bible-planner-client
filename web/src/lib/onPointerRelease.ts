/** Runs `action` once the pointer pressed now is let go or taken away, wherever on the page that happens. */
export function onPointerRelease(action: () => void) {
  const listeners = new AbortController()
  const release = () => {
    listeners.abort()
    action()
  }
  window.addEventListener('pointerup', release, { signal: listeners.signal })
  window.addEventListener('pointercancel', release, { signal: listeners.signal })
}
