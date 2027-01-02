import { useEffect, useRef } from 'react'

import { useConnectionActions } from './connectionActions'

/** Tries again by itself once what failed works, so nobody has to reload the page. A null cause tries nothing. */
export function useRetryWhenFixed(cause: string | null, isCostly: boolean, onRetry: () => void) {
  const actions = useConnectionActions()
  const onRetryRef = useRef(onRetry)
  useEffect(() => {
    onRetryRef.current = onRetry
  })
  useEffect(() => {
    if (!actions || cause === null) return
    const watch = actions.observeFixed(cause, isCostly, () => {
      onRetryRef.current()
    })
    return () => {
      watch.cancel()
    }
  }, [actions, cause, isCostly])
}
