import { useRef, type ReactNode } from 'react'

import { useIsNearScreen } from '@/lib/useIsNearScreen'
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
export function LoadedCover({ className, ...props }: Props & { className?: string }) {
  const ref = useRef<HTMLSpanElement>(null)
  const isNear = useIsNearScreen(ref, { margin: '100% 0px', isKeptWhileHidden: true })
  return (
    <span ref={ref} className={cn('relative block overflow-hidden bg-muted', className)}>
      {isNear && <ObservedCover key={`${props.kind}-${props.bookId}`} {...props} />}
    </span>
  )
}
