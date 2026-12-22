import { useCallback, useEffect, useMemo, useState } from 'react'

import type { SkipFeedback } from './stageActions'

/** How long the "-10" or "+10" of a skip stays over the picture. */
const SKIP_FEEDBACK_MS = 700

/** The seconds a run of skips to one side added up to, by double clicks or by keys, until they stop. */
export function useSkipFeedback(): SkipFeedback {
  const [run, setRun] = useState<{ seconds: number; id: number } | null>(null)
  useEffect(() => {
    if (run === null) return
    const timer = window.setTimeout(() => {
      setRun(null)
    }, SKIP_FEEDBACK_MS)
    return () => {
      window.clearTimeout(timer)
    }
  }, [run])
  const show = useCallback((seconds: number) => {
    setRun((previous) => {
      const isSameSide = previous !== null && Math.sign(previous.seconds) === Math.sign(seconds)
      return { seconds: (isSameSide ? previous.seconds : 0) + seconds, id: (previous?.id ?? 0) + 1 }
    })
  }, [])
  return useMemo(() => ({ run, show }), [run, show])
}
