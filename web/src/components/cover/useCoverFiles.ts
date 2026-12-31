import { CoverPresenter, type JsCover } from 'bibleplanner-shared'
import { useMemo } from 'react'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import type { CoverKind, DrawableCover } from './model'

/**
 * The files of a cover, for as long as the component is mounted: undefined until the device was looked at, and null
 * while there is no cover to draw. One that downloads later replaces the null.
 */
export function useCoverFiles(bookId: string, kind: CoverKind): DrawableCover | null | undefined {
  const presenter = usePresenter(() => new CoverPresenter(bookId, kind))
  const cover = useWatch(presenter, (p, onChange: (cover: JsCover) => void) => p.observeCover(onChange))
  return useMemo(() => {
    if (cover === null) return undefined
    const { coloredJson, greyJson } = cover
    return coloredJson == null ? null : { coloredJson, greyJson }
  }, [cover])
}
