import { CoverPresenter, type JsCover } from 'bibleplanner-shared'
import { useRef, type ReactNode } from 'react'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { useIsNearScreen } from '@/lib/useIsNearScreen'
import { cn } from '@/lib/utils'
import { CoverDrawing, type CoverAppearance } from './CoverDrawing'
import type { CoverKind } from './model'

interface Props extends CoverAppearance {
  bookId: string
  kind: CoverKind
  /** What shows when there is no cover: offline before the first download, say. */
  fallback: ReactNode
}

function ObservedCover({ bookId, kind, fallback, ...appearance }: Props) {
  const presenter = usePresenter(() => new CoverPresenter(bookId, kind))
  const cover = useWatch(presenter, (p, onChange: (cover: JsCover) => void) => p.observeCover(onChange))
  if (cover === null) return null
  const { coloredJson, greyJson } = cover
  if (coloredJson == null) return fallback
  return <CoverDrawing cover={{ coloredJson, greyJson }} fallback={fallback} {...appearance} />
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
