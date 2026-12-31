import { useEffect } from 'react'

/**
 * Tells the ViewModel that the finale it plays isn't drawn, since closing the screen would count it as seen. By the state
 * and not as the drawing fails: a cover may have failed long before its finale was asked for.
 */
export function useFinaleNotDrawn(isNotDrawn: boolean, events: { handleCoverFail(): void }) {
  useEffect(() => {
    if (isNotDrawn) events.handleCoverFail()
  }, [isNotDrawn, events])
}
