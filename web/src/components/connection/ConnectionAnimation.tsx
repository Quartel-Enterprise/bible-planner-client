import { useEffect, useRef, useState } from 'react'

import { loadLottie } from '@/components/cover/loadLottie'
import { useIsDarkTheme } from '@/lib/useIsDarkTheme'
import { useMediaQuery } from '@/lib/useMediaQuery'
import { cn } from '@/lib/utils'
import { useConnectionActions } from './connectionActions'

/** The frame shown to whoever turned motion off, as ConnectionAnimations.STILL_FRAME: every part is in place. */
const STILL_FRAME = 140

/** The book and the cloud that tell what happened. The title says the same, so a screen reader skips it. */
export function ConnectionAnimation({ cause, className }: { cause: string; className?: string }) {
  const actions = useConnectionActions()
  const containerRef = useRef<HTMLDivElement>(null)
  const isDark = useIsDarkTheme()
  const [hasFailed, setHasFailed] = useState(false)
  const isMotionReduced = useMediaQuery('(prefers-reduced-motion: reduce)')
  useEffect(() => {
    const container = containerRef.current
    if (!actions || !container) return
    let isGone = false
    let destroy: (() => void) | undefined
    loadLottie()
      .then((lottie) => {
        if (isGone) return
        const animation = lottie.loadAnimation({
          container,
          renderer: 'svg',
          loop: !isMotionReduced,
          autoplay: !isMotionReduced,
          animationData: JSON.parse(actions.readAnimation(cause, isDark)) as unknown,
        })
        if (isMotionReduced) animation.goToAndStop(STILL_FRAME, true)
        destroy = () => {
          animation.destroy()
        }
      })
      .catch(() => {
        // Why: without a connection the player itself may not download; the text says everything the drawing does.
        if (!isGone) setHasFailed(true)
      })
    return () => {
      isGone = true
      destroy?.()
    }
  }, [actions, cause, isDark, isMotionReduced])
  if (!actions || hasFailed) return null
  return <div ref={containerRef} aria-hidden className={cn('aspect-[320/220] w-full', className)} />
}
