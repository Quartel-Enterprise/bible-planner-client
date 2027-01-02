import { useCallback, useEffect, useMemo, useState } from 'react'

/** The seconds the last skips added up to, back when negative; id changes with each skip. */
export interface SkipRun {
  readonly seconds: number
  readonly id: number
}

/** The skips being shown, until they stop, and how to add one. */
export interface SkipRunControl {
  readonly run: SkipRun | null
  readonly show: (seconds: number) => void
}

/** How long the "-10" or "+10" of a skip stays in view. */
const SKIP_RUN_MS = 700

/** The seconds a run of skips to one side added up to, by double clicks or by keys, until they stop. */
export function useSkipRun(): SkipRunControl {
  const [run, setRun] = useState<SkipRun | null>(null)
  useEffect(() => {
    if (run === null) return
    const timer = window.setTimeout(() => {
      setRun(null)
    }, SKIP_RUN_MS)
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
