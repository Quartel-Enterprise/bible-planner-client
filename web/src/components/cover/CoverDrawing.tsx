import { useEffect, useEffectEvent, useRef, useState, type ReactNode } from 'react'

import { useIsNearScreen } from '@/lib/useIsNearScreen'
import { useIsScrolling } from '@/lib/useIsScrolling'
import { useMediaQuery } from '@/lib/useMediaQuery'
import { cn } from '@/lib/utils'
import { CoverPlayer } from './CoverPlayer'
import { loadLottie } from './loadLottie'
import type { Cover, CoverSegment } from './model'

/** How a cover shows, whichever its files are. */
export interface CoverAppearance {
  /** The share of the book read, from 0 (grey) to 1. A change rises, or falls, on the way. A series' cover ignores it. */
  share: number
  segment?: CoverSegment
  /**
   * Whether it may move: false for a still picture, frame 0 or the one after the finale. It never moves out of the
   * window or when the system asks for less motion, whatever this says.
   */
  canMove: boolean
  /** Holds the picture while the page scrolls, for a list: moving many covers and scrolling is too much for a slow phone. */
  pausesOnScroll?: boolean
  /** The finale was played, or skipped because the cover can't move. */
  onFinaleEnd?: () => void
}

interface Props extends CoverAppearance {
  cover: Cover & { coloredJson: string }
  /** Drawn instead when the cover can't be: its player didn't download, or its file can't be read. */
  fallback?: ReactNode
  className?: string
}

/**
 * Draws a cover over its positioned ancestor, cutting it from the top where the shapes differ. It is decoration: the
 * book's name beside it is what a screen reader says.
 */
export function CoverDrawing({
  cover,
  share,
  segment = 'loop',
  canMove,
  pausesOnScroll = false,
  onFinaleEnd,
  fallback,
  className,
}: Props) {
  const rootRef = useRef<HTMLSpanElement>(null)
  const greyRef = useRef<HTMLSpanElement>(null)
  const coloredRef = useRef<HTMLSpanElement>(null)
  const [player, setPlayer] = useState<CoverPlayer | null>(null)
  const [hasFailed, setHasFailed] = useState(false)
  const isOnScreen = useIsNearScreen(rootRef)
  const isMotionReduced = useMediaQuery('(prefers-reduced-motion: reduce)')
  const isStill = !canMove || isMotionReduced
  const isScrolling = useIsScrolling(pausesOnScroll && !isStill)
  const { coloredJson, greyJson } = cover

  const handleFinaleEnd = useEffectEvent(() => {
    onFinaleEnd?.()
  })
  const handleError = useEffectEvent((error: unknown) => {
    console.warn('A cover could not be drawn', error)
    setHasFailed(true)
  })
  const createPlayer = useEffectEvent((lottie: Awaited<ReturnType<typeof loadLottie>>) => {
    if (!greyRef.current || !coloredRef.current) return null
    return new CoverPlayer(
      lottie,
      { grey: greyRef.current, colored: coloredRef.current },
      { coloredJson, greyJson },
      { share, segment },
      { onFinaleEnd: handleFinaleEnd, onError: handleError },
    )
  })

  useEffect(() => {
    let created: CoverPlayer | null = null
    let isGone = false
    loadLottie()
      .then((lottie) => {
        if (isGone) return
        created = createPlayer(lottie)
        setPlayer(created)
        setHasFailed(false)
      })
      .catch((error: unknown) => {
        if (!isGone) handleError(error)
      })
    return () => {
      isGone = true
      created?.destroy()
      setPlayer(null)
    }
  }, [coloredJson, greyJson])

  useEffect(() => {
    if (!player) return
    player.setGoal({ share, segment })
    if (isStill) player.showStill()
  }, [player, share, segment, isStill])

  useEffect(() => {
    if (!player) return
    player.setMoving(!isStill && isOnScreen && !isScrolling)
    // Why: a cover is drawn before it comes on screen, and a finale nobody saw isn't over.
    if (isStill && isOnScreen) player.endFinale()
  }, [player, segment, isStill, isOnScreen, isScrolling])

  return (
    <span ref={rootRef} aria-hidden className={cn('absolute inset-0 block overflow-hidden', className)}>
      <span ref={greyRef} className="absolute inset-0 block" />
      <span ref={coloredRef} className="absolute inset-0 block" />
      {hasFailed && fallback}
    </span>
  )
}
