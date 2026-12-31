import { useLayoutEffect, useState, type RefObject } from 'react'

import { clamp } from '@/lib/clamp'
import { CARD_MIN_WIDTH, cutFromAbove, ease, FOLD_MS, isFoldedAt, mix, mixBoxes } from './coverFold'

const CARD_RADIUS = 24
const THUMBNAIL_RADIUS = 9
/** How far the cover has folded when the bar's name starts to show. */
const NAMED_FROM = 0.8

/** The elements of the page the fold measures and moves. */
interface Parts {
  /** What scrolls, from its very top. */
  page: HTMLElement
  /** Sticks to the top of the window or of the panel. */
  bar: HTMLElement
  /** The bar's surface, under the cover from edge to edge and under the thumbnail, and over a card. */
  backdrop: HTMLElement
  /** The bar's lower line. */
  line: HTMLElement
  /** The bar's small name, which stands in for the page's once that one is gone. */
  barTitle: HTMLElement
  /** The room the bar keeps for the thumbnail. */
  thumbnail: HTMLElement
  /** Holds the cover over the page, and sticks once nothing of it is left under the bar. */
  layer: HTMLElement
  /** The cover's place at rest. */
  rest: HTMLElement
  /** The cover's frame, which leaves that place as it folds. */
  frame: HTMLElement
  /** The drawing in the frame, resting on its bottom. */
  drawing: HTMLElement
  /** The page's own name. */
  name: HTMLElement
}

/*
 * Why: written on the elements and not through React, since it follows every frame of a scroll. The cover's own frame is
 * written only as it folds and once folded: open, it just scrolls with the page, which cuts it from above.
 */
class CoverFold {
  private readonly parts: Parts
  private readonly onFoldChange: (isFolded: boolean) => void
  private isFolded: boolean | null = null
  /** How far the fold went, from 0 (open) to 1 (the thumbnail). */
  private progress = 0
  private request: number | null = null
  private reservation: number | null = null

  constructor(parts: Parts, onFoldChange: (isFolded: boolean) => void) {
    this.parts = parts
    this.onFoldChange = onFoldChange
  }

  readonly place = () => {
    const { page, bar } = this.parts
    const pageBox = page.getBoundingClientRect()
    // Why: a screen over the book hides it, and it comes back as it was left.
    if (pageBox.width === 0) return
    const barBox = bar.getBoundingClientRect()
    const isCard = pageBox.width >= CARD_MIN_WIDTH
    const range = this.rangeOf(barBox, isCard)
    const isFolded = isFoldedAt((barBox.top - pageBox.top) / range, this.isFolded ?? false)
    if (isFolded !== this.isFolded) {
      const isFirst = this.isFolded === null
      this.isFolded = isFolded
      this.onFoldChange(isFolded)
      this.moveTo(isFolded ? 1 : 0, isFirst)
    }
    this.draw(barBox, isCard)
  }

  /** Makes a short book tall enough to scroll until its cover folds and its name goes to the bar. */
  readonly reserveHeight = () => {
    const { page, bar, name } = this.parts
    const pageBox = page.getBoundingClientRect()
    if (pageBox.width === 0) return
    const barBox = bar.getBoundingClientRect()
    const range = this.rangeOf(barBox, pageBox.width >= CARD_MIN_WIDTH)
    const nameBottom = name.getBoundingClientRect().bottom - pageBox.top - barBox.height
    page.style.minHeight = `calc(100lvh + ${String(Math.ceil(Math.max(nameBottom, range)))}px)`
  }

  readonly followResize = () => {
    this.place()
    // Why: the page is one of the elements observed, and a size changed while they are told of theirs is an error.
    this.reservation ??= requestAnimationFrame(() => {
      this.reservation = null
      this.reserveHeight()
    })
  }

  private stop() {
    if (this.request !== null) cancelAnimationFrame(this.request)
    this.request = null
  }

  /** How far the page scrolls until nothing of the cover is left under the bar. */
  private rangeOf(barBox: DOMRect, isCard: boolean): number {
    return Math.max(1, this.parts.layer.offsetHeight - (isCard ? 0 : barBox.height))
  }

  /** Leaves the page as its classes draw it. */
  clear() {
    this.stop()
    if (this.reservation !== null) cancelAnimationFrame(this.reservation)
    this.reservation = null
    const { page, backdrop, line, barTitle, layer, frame, drawing } = this.parts
    for (const element of [page, backdrop, line, barTitle, layer, frame, drawing]) element.removeAttribute('style')
  }

  private moveTo(goal: number, isAtOnce: boolean) {
    this.stop()
    if (isAtOnce || window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
      this.progress = goal
      return
    }
    const from = this.progress
    let start: number | null = null
    const step = (time: number) => {
      start ??= time
      const share = clamp((time - start) / FOLD_MS, 0, 1)
      this.progress = mix(from, goal, ease(share))
      this.request = share < 1 ? requestAnimationFrame(step) : null
      this.place()
    }
    this.request = requestAnimationFrame(step)
  }

  private draw(barBox: DOMRect, isCard: boolean) {
    const { backdrop, line, barTitle, thumbnail, layer, rest, frame, drawing, name } = this.parts
    const { progress } = this
    // Why: every box is read before anything is written, so the browser lays the page out once a frame and not twice.
    const nameBox = name.getBoundingClientRect()
    const restBox = progress === 0 ? null : rest.getBoundingClientRect()
    const thumbnailBox = progress === 0 ? null : thumbnail.getBoundingClientRect()
    const gone = nameBox.height === 0 ? 0 : clamp((barBox.bottom - nameBox.top) / nameBox.height, 0, 1)
    // Why: the cover crosses the name's place on its way to the thumbnail, so the name waits for the end of it.
    const named = String(Math.min(gone, clamp((progress - NAMED_FROM) / (1 - NAMED_FROM), 0, 1)))
    line.style.opacity = named
    barTitle.style.opacity = named
    backdrop.style.opacity = isCard ? '' : String(progress)
    if (restBox === null || thumbnailBox === null) {
      layer.style.zIndex = ''
      frame.removeAttribute('style')
      drawing.style.height = ''
      return
    }
    const edge = isCard ? barBox.bottom : barBox.top
    const box = mixBoxes(
      cutFromAbove(restBox, edge - restBox.top, thumbnailBox.height),
      {
        left: thumbnailBox.left - restBox.left,
        top: thumbnailBox.top - restBox.top,
        width: thumbnailBox.width,
        height: thumbnailBox.height,
      },
      progress,
    )
    layer.style.zIndex = '10'
    frame.style.inset = 'auto'
    frame.style.left = `${String(box.left)}px`
    frame.style.top = `${String(box.top)}px`
    frame.style.width = `${String(box.width)}px`
    frame.style.height = `${String(box.height)}px`
    frame.style.borderRadius = `${String(mix(isCard ? CARD_RADIUS : 0, THUMBNAIL_RADIUS, progress))}px`
    // Why: the color reaches a share of the whole drawing, so it would jump if the drawing were cut at once.
    drawing.style.height = `${String(mix(restBox.height, box.height, progress))}px`
  }
}

/** Finds the parts, each marked with its name in data-cover-part. */
function partsOf(page: HTMLElement): Parts {
  const part = (name: Exclude<keyof Parts, 'page'>) => {
    const element = page.querySelector<HTMLElement>(`[data-cover-part="${name}"]`)
    if (!element) throw new Error(`The book's page has no ${name} for its cover`)
    return element
  }
  return {
    page,
    bar: part('bar'),
    backdrop: part('backdrop'),
    line: part('line'),
    barTitle: part('barTitle'),
    thumbnail: part('thumbnail'),
    layer: part('layer'),
    rest: part('rest'),
    frame: part('frame'),
    drawing: part('drawing'),
    name: part('name'),
  }
}

/**
 * Folds the cover of a book's page into the thumbnail of its bar as the page scrolls, and back, wherever it scrolls:
 * the window, or the panel beside the books. The page marks its parts with data-cover-part. Returns whether the cover
 * is folded, or on its way to it.
 */
export function useCoverFold(pageRef: RefObject<HTMLElement | null>, isEnabled: boolean): boolean {
  const [isFolded, setIsFolded] = useState(false)
  useLayoutEffect(() => {
    const page = pageRef.current
    if (!page || !isEnabled) return
    const parts = partsOf(page)
    const fold = new CoverFold(parts, setIsFolded)
    fold.place()
    fold.reserveHeight()
    const observer = typeof ResizeObserver === 'undefined' ? null : new ResizeObserver(fold.followResize)
    for (const element of [parts.page, parts.bar, parts.layer, parts.name]) observer?.observe(element)
    // Why: it captures, since the scroll of a panel doesn't bubble.
    const options = { capture: true, passive: true }
    document.addEventListener('scroll', fold.place, options)
    return () => {
      document.removeEventListener('scroll', fold.place, options)
      observer?.disconnect()
      fold.clear()
      setIsFolded(false)
    }
  }, [pageRef, isEnabled])
  return isFolded
}
