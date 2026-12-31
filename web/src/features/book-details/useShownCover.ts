import { useCallback, useEffect, useState, useSyncExternalStore, type RefObject } from 'react'

import type { DrawableCover } from '@/components/cover/model'

function isScrolled(element: Element): boolean {
  // Why: the page keeps its place under another screen (hidden, by the back stack's host), and the window's is the other's.
  if (element.closest('[hidden]')) return true
  // Why: the panel beside the books scrolls on its own, and the window's scroll is then the books'.
  for (let parent = element.parentElement; parent && parent !== document.body; parent = parent.parentElement) {
    if (['auto', 'scroll'].includes(getComputedStyle(parent).overflowY)) return parent.scrollTop > 0
  }
  return window.scrollY > 0
}

/** Whether the page is at its top, in the window or in the panel it scrolls in. Looked at only while enabled. */
function useIsAtTop(ref: RefObject<Element | null>, isEnabled: boolean): boolean {
  const subscribe = useCallback(
    (onChange: () => void) => {
      if (!isEnabled) return () => undefined
      // Why: it captures, since the scroll of a panel doesn't bubble.
      const options = { capture: true, passive: true }
      document.addEventListener('scroll', onChange, options)
      // Why: a page that comes back from under another screen, at its top, tells no scroll, but it has a size again.
      const observer = typeof ResizeObserver === 'undefined' ? null : new ResizeObserver(onChange)
      if (ref.current) observer?.observe(ref.current)
      return () => {
        observer?.disconnect()
        document.removeEventListener('scroll', onChange, options)
      }
    },
    [ref, isEnabled],
  )
  return useSyncExternalStore(subscribe, () => isEnabled && ref.current !== null && !isScrolled(ref.current))
}

/**
 * The cover the page is laid out for: undefined until it is known whether there is one, null for the page without it.
 * Files that come once the page was drawn without them wait for it to be at its top, since the cover would push what
 * the person is reading down. A cover that can't be drawn counts as none until the network is back, as its player may
 * be what didn't download.
 */
export function useShownCover(files: DrawableCover | null | undefined, pageRef: RefObject<Element | null>) {
  const [failed, setFailed] = useState<DrawableCover | null>(null)
  const drawable = files != null && files === failed ? null : files
  const [shown, setShown] = useState(drawable)
  const isLate = shown === null && drawable != null
  const isAtTop = useIsAtTop(pageRef, isLate)
  if (drawable !== undefined && drawable !== shown && (!isLate || isAtTop)) setShown(drawable)

  useEffect(() => {
    if (!failed) return
    const retry = () => {
      setFailed(null)
    }
    window.addEventListener('online', retry)
    return () => {
      window.removeEventListener('online', retry)
    }
  }, [failed])

  const onCoverFail = useCallback(() => {
    setFailed(files ?? null)
  }, [files])
  return { cover: shown, onCoverFail }
}
