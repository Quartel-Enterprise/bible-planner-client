import { useEffect, type RefObject } from 'react'

import { scrollBehavior } from '@/lib/utils'
import { scrollingPanelOf } from './scrollingPanel'

/**
 * Takes the page back to its top when its finale starts, where the cover is unfolded: the cover holds the finale until
 * then. Only once, so a person who scrolls away meanwhile is let go, and finds the finale waiting at the top.
 */
export function useFinaleAtTop(pageRef: RefObject<Element | null>, isPlaying: boolean) {
  useEffect(() => {
    if (!isPlaying || !pageRef.current) return
    const scroller = scrollingPanelOf(pageRef.current) ?? window
    scroller.scrollTo({ top: 0, behavior: scrollBehavior() })
  }, [pageRef, isPlaying])
}
