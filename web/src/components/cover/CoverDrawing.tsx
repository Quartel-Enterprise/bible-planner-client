import { useEffect, useEffectEvent, useRef, useState, type ReactNode } from 'react'

import { useIsNearScreen } from '@/lib/useIsNearScreen'
import { useIsScrolling, waitForScrollEnd } from '@/lib/useIsScrolling'
import { useMediaQuery } from '@/lib/useMediaQuery'
import { cn } from '@/lib/utils'
import { CoverPlayer } from './CoverPlayer'
import { loadLottie } from './loadLottie'
import type { CoverSegment, DrawableCover } from './model'

/** How a cover shows, whichever its files are. */
export interface CoverAppearance {
  /** The share of the book read, from 0 (grey) to 1. A change rises, or falls, on the way. A series' cover ignores it. */
  share: number
  /** The share it is first drawn with, for one that comes on screen still to rise to its share. */
  initialShare?: number
  segment?: CoverSegment
  /**
   * Whether it may move: false for a still picture, frame 0 or the one after the finale. It never moves out of the
   * window or when the system asks for less motion, whatever this says.
   */
  canMove: boolean
  /**
   * For a list, where moving many covers is too much for a slow phone: draws the file's 30 pictures a second and not the
   * ones between them, and holds the picture while the page scrolls.
   */
  isOneOfMany?: boolean
  /**
   * Holds the frame it shows, for a cover shrunk to a thumbnail, and goes on from it when let go. The color still
   * follows the share, and a finale asked for meanwhile waits.
   */
  isHeld?: boolean
  /**
   * For a list whose covers have a picture under them: reading and drawing a cover is too much for a slow phone while
   * the page scrolls, so one that comes near waits for the scroll to end. Without a picture its box would stay empty.
   */
  isLoadedAtRest?: boolean
  /** The finale was played, or skipped because the cover can't move. */
  onFinaleEnd?: () => void
}

interface Props extends CoverAppearance {
  cover: DrawableCover
  /** Drawn instead when the cover can't be: its player didn't download, or its file can't be read. */
  fallback?: ReactNode
  /** The cover can't be drawn, for a page that looks different without it. */
  onFail?: () => void
  className?: string
}

/**
 * Draws a cover over its positioned ancestor, cutting it from the top where the shapes differ. It is decoration: the
 * book's name beside it is what a screen reader says.
 */
export function CoverDrawing({
  cover,
  share,
  initialShare = share,
  segment = 'loop',
  canMove,
  isOneOfMany = false,
  isHeld = false,
  isLoadedAtRest = false,
  onFinaleEnd,
  fallback,
  onFail,
  className,
}: Props) {
  const rootRef = useRef<HTMLSpanElement>(null)
  const greyRef = useRef<HTMLSpanElement>(null)
  const coloredRef = useRef<HTMLSpanElement>(null)
  const [player, setPlayer] = useState<CoverPlayer | null>(null)
  const [hasFailed, setHasFailed] = useState(false)
  const [attempt, setAttempt] = useState(0)
  const isOnScreen = useIsNearScreen(rootRef)
  const isMotionReduced = useMediaQuery('(prefers-reduced-motion: reduce)')
  const isStill = !canMove || isMotionReduced
  const isScrolling = useIsScrolling(isOneOfMany && !isStill)
  const { coloredJson, greyJson } = cover

  const handleFinaleEnd = useEffectEvent(() => {
    onFinaleEnd?.()
  })
  const handleError = useEffectEvent((error: unknown) => {
    console.warn('A cover could not be drawn', error)
    setHasFailed(true)
    onFail?.()
  })
  const createPlayer = useEffectEvent((lottie: Awaited<ReturnType<typeof loadLottie>>) => {
    if (!greyRef.current || !coloredRef.current) return null
    return new CoverPlayer(
      lottie,
      { grey: greyRef.current, colored: coloredRef.current },
      { coloredJson, greyJson },
      { share: initialShare, segment },
      { onFinaleEnd: handleFinaleEnd, onError: handleError },
    )
  })

  useEffect(() => {
    let created: CoverPlayer | null = null
    let isGone = false
    loadLottie()
      .then(async (lottie) => {
        // Why: the files or the player may come in the middle of a later scroll.
        if (isLoadedAtRest) await waitForScrollEnd()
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
  }, [coloredJson, greyJson, attempt, isLoadedAtRest])

  // Why: a page opened offline may have the files and not their player, which comes with the network.
  useEffect(() => {
    if (!hasFailed) return
    const retry = () => {
      setAttempt((count) => count + 1)
    }
    window.addEventListener('online', retry)
    return () => {
      window.removeEventListener('online', retry)
    }
  }, [hasFailed])

  useEffect(() => {
    if (!player) return
    player.setHeld(isHeld)
    player.setGoal({ share, segment })
    if (isStill) player.showStill()
  }, [player, share, segment, isStill, isHeld])

  useEffect(() => {
    if (!player) return
    player.setMoving(!isStill && isOnScreen && !isScrolling, isOneOfMany)
    // Why: a cover is drawn before it comes on screen, and a finale nobody saw isn't over.
    if (isStill && isOnScreen && !isHeld) player.endFinale()
  }, [player, segment, isStill, isHeld, isOnScreen, isScrolling, isOneOfMany])

  return (
    <span ref={rootRef} aria-hidden className={cn('absolute inset-0 block overflow-hidden', className)}>
      <span ref={greyRef} className="absolute inset-0 block" />
      <span ref={coloredRef} className="absolute inset-0 block" />
      {hasFailed && fallback}
    </span>
  )
}
