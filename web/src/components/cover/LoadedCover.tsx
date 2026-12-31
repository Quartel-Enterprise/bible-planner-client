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

/** The value, or while the page scrolls the last one it had at rest. */
function useValueAtRest(value: boolean, isEnabled: boolean): boolean {
  const isScrolling = useIsScrolling(isEnabled)
  const [valueAtRest, setValueAtRest] = useState(false)
  const current = isScrolling ? valueAtRest : value
  if (isEnabled && current !== valueAtRest) setValueAtRest(current)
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
 * meanwhile, so a list doesn't move under the reader. With isLoadedAtRest it does so once the cover is on the screen.
 */
export function LoadedCover({ className, ...props }: Props & { className?: string }) {
  const isLoadedAtRest = props.isLoadedAtRest === true
  const ref = useRef<HTMLSpanElement>(null)
  // Why: nothing is read ahead of a scroll at rest, and all that is due when it ends is read at once.
  const margin = isLoadedAtRest ? '0px' : '100% 0px'
  const isNear = useIsNearScreen(ref, { margin, isKeptWhileHidden: true })
  const isLoaded = useValueAtRest(isNear, isLoadedAtRest)
  return (
    <span ref={ref} className={cn('relative block overflow-hidden bg-muted', className)}>
      {isLoaded && <ObservedCover key={`${props.kind}-${props.bookId}`} {...props} />}
    </span>
  )
}
