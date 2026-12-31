import { useRef, useState, type ReactNode } from 'react'

import { useIsNearScreen } from '@/lib/useIsNearScreen'
import { useIsScrolling } from '@/lib/useIsScrolling'
import { cn } from '@/lib/utils'
import { CoverDrawing, type CoverAppearance } from './CoverDrawing'
import type { CoverKind } from './model'
import { useCoverFiles } from './useCoverFiles'

interface Props extends CoverAppearance {
  bookId: string
  kind: CoverKind
  /** What shows when there is no cover: offline before the first download, say. */
  fallback: ReactNode
}

interface LoadedCoverProps extends Props {
  /**
   * For a list whose covers have a picture under them: reading and drawing a cover is too much for a slow phone while
   * the page scrolls, so one that comes near waits for the scroll to end. Without a picture its box would stay empty.
   */
  isLoadedAtRest?: boolean
  className?: string
}

/** The value, or while the page scrolls the last one it had at rest. */
function useValueAtRest(value: boolean, isEnabled: boolean): boolean {
  const isScrolling = useIsScrolling(isEnabled)
  const [valueAtRest, setValueAtRest] = useState(false)
  const current = isScrolling ? valueAtRest : value
  if (current !== valueAtRest) setValueAtRest(current)
  return current
}

function ObservedCover({ bookId, kind, fallback, ...appearance }: Props) {
  const cover = useCoverFiles(bookId, kind)
  if (cover === undefined) return null
  if (cover === null) return fallback
  return <CoverDrawing cover={cover} fallback={fallback} {...appearance} />
}

/**
 * A cover with its files, some 300 KB of text: the browser reads and draws them once the cover comes within a window's
 * height of the screen, and lets go of them when it is farther. className gives the box its size, which it keeps
 * meanwhile, so a list doesn't move under the reader.
 */
export function LoadedCover({ className, isLoadedAtRest = false, ...props }: LoadedCoverProps) {
  const ref = useRef<HTMLSpanElement>(null)
  const isNear = useIsNearScreen(ref, { margin: '100% 0px', isKeptWhileHidden: true })
  const isLoaded = useValueAtRest(isNear, isLoadedAtRest)
  return (
    <span ref={ref} className={cn('relative block overflow-hidden bg-muted', className)}>
      {isLoaded && <ObservedCover key={`${props.kind}-${props.bookId}`} {...props} />}
    </span>
  )
}
