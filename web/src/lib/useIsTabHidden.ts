import { useSyncExternalStore } from 'react'

function subscribe(onChange: () => void) {
  document.addEventListener('visibilitychange', onChange)
  return () => {
    document.removeEventListener('visibilitychange', onChange)
  }
}

/** Whether nobody can see the tab: another one is in front of it, or the browser is minimized or covered. */
export function useIsTabHidden(): boolean {
  return useSyncExternalStore(subscribe, () => document.hidden)
}
