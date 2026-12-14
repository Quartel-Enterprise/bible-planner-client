import { Minus, Plus, X } from 'lucide-react'
import { useCallback, useEffect, useRef, useState, type CSSProperties, type RefObject } from 'react'

import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import { cssPixels } from '@/lib/cssPixels'
import { clamp } from '@/lib/clamp'
import { useMediaQuery } from '@/lib/useMediaQuery'
import { cn } from '@/lib/utils'
import { useIsTopScreen } from '@/navigation/screenVisibility'
import { readerLineHeight, readerWideQuery } from './readerFonts'
import type { ReadEvents, ReaderSettings } from './model'

/** The room the band adds around the lines it lights, which the reader spaces by readerLineHeight. */
const BAND_EXTRA_HEIGHT = 14
/** Where the band starts under the top of what it may light: the chapter's title, as on the apps. */
const INITIAL_BAND_INSET = 24
/** The room the floating bar takes at the bottom of the pane, which the band stops above. */
const BAR_RESERVE = 72
/** A desktop: wide enough for the side navigation and driven by a mouse, where the band follows the pointer alone. */
const DESKTOP_QUERY = '(min-width: 1024px) and (pointer: fine)'

interface Bounds {
  /** The layout the bounds were measured for, so a change of layout doesn't place the band by the other one's. */
  readonly isWide: boolean
  /** The reading pane's left and right edges and the stretch of it the band may light, in the viewport's pixels. */
  readonly left: number
  readonly right: number
  readonly litTop: number
  readonly litBottom: number
  /** Where the band starts until it is moved: a little under the top of the text. Read once, so it isn't compared. */
  readonly start: number
  /** What floats over the page's bottom (the verse selection panel), which the ruler's bar stands on. */
  readonly overlayHeight: number
  /** The viewport's width without its scroll bar, which a fixed element's right edge counts from. */
  readonly viewportWidth: number
}

/*
 * Why: wider, the reader's own bottom (the listening mini player, all its sticky bottom holds there) and an episode's
 * mini player under it, which the lit area ends above, so its scrim doesn't dim them. A phone's ruler covers the whole
 * screen, its bar of actions included.
 */
function readerBottomHeight(isWide: boolean): number {
  return isWide ? cssPixels('--reader-bar-height') + cssPixels('--mini-player-height') : 0
}

/*
 * Why: what floats over the lit area's bottom, which the band and the bar stay above: the verse selection panel's
 * height, as VerseSelectionContent sets it, less the reader's bottom the lit area already ends above.
 */
function bottomOverlayHeight(isWide: boolean): number {
  return Math.max(0, cssPixels('--bottom-overlay-height') - readerBottomHeight(isWide))
}

/*
 * Why: the band is drawn fixed over the viewport, so it follows the reading pane's place there: the pane moves with
 * the window's size, and on a wider screen its lit top is under the sticky row of actions, which a scroll can move.
 * Bounds measured for the other layout read as none, until the layout's own are measured. A screen pushed over the
 * reader hides it, so it stops measuring until it is the top screen again.
 */
function useBounds(
  paneRef: RefObject<HTMLElement | null>,
  litTopRef: RefObject<HTMLElement | null>,
  isWide: boolean,
  isActive: boolean,
): Bounds | null {
  const [bounds, setBounds] = useState<Bounds | null>(null)
  useEffect(() => {
    const pane = paneRef.current
    if (!pane || !isActive) return
    // Why: read from the style only when it changes, not on every scroll, which would recalculate the styles.
    let overlayHeight = bottomOverlayHeight(isWide)
    let readerBottom = readerBottomHeight(isWide)
    const measureOverlay = () => {
      overlayHeight = bottomOverlayHeight(isWide)
      readerBottom = readerBottomHeight(isWide)
      measure()
    }
    const measure = () => {
      const paneRect = pane.getBoundingClientRect()
      const litTop = Math.max(0, isWide ? (litTopRef.current?.getBoundingClientRect().bottom ?? paneRect.top) : 0)
      // Why: on a phone the page scrolls under the sticky header, so the band starts below whichever is lower.
      const headerBottom = pane.querySelector('header')?.getBoundingClientRect().bottom ?? 0
      const mainTop = pane.querySelector('main')?.getBoundingClientRect().top ?? 0
      const textTop = isWide ? litTop : Math.max(headerBottom, mainTop)
      setBounds((current) => {
        const next = {
          isWide,
          left: isWide ? paneRect.left : 0,
          right: isWide ? paneRect.right : window.innerWidth,
          litTop,
          litBottom: window.innerHeight - readerBottom,
          start: textTop + INITIAL_BAND_INSET,
          overlayHeight,
          viewportWidth: document.documentElement.clientWidth || window.innerWidth,
        }
        const isSame =
          current?.isWide === next.isWide &&
          current.left === next.left &&
          current.right === next.right &&
          current.litTop === next.litTop &&
          current.litBottom === next.litBottom &&
          current.overlayHeight === next.overlayHeight &&
          current.viewportWidth === next.viewportWidth
        return isSame ? current : next
      })
    }
    measure()
    // Why: jsdom has no ResizeObserver; the window's own events still keep the bounds.
    const observer = typeof ResizeObserver === 'function' ? new ResizeObserver(measure) : null
    observer?.observe(pane)
    // Why: the verse selection panel's height arrives as a style on <html>, which nothing else reports.
    const styleObserver = new MutationObserver(measureOverlay)
    styleObserver.observe(document.documentElement, { attributes: true, attributeFilter: ['style'] })
    window.addEventListener('resize', measureOverlay)
    window.addEventListener('scroll', measure, { capture: true, passive: true })
    return () => {
      observer?.disconnect()
      styleObserver.disconnect()
      window.removeEventListener('resize', measureOverlay)
      window.removeEventListener('scroll', measure, { capture: true })
    }
  }, [paneRef, litTopRef, isWide, isActive])
  return bounds?.isWide === isWide ? bounds : null
}

function isTyping(target: EventTarget | null): boolean {
  return (
    target instanceof HTMLElement &&
    (target.isContentEditable || ['INPUT', 'TEXTAREA', 'SELECT'].includes(target.tagName))
  )
}

/*
 * Why: a dialog route (the appearance sheet, the Bible versions) opens over the reader without making it lose the top
 * screen, so its keys are told apart by where they land and by an open dialog: Radix's dialogs don't set aria-modal,
 * so any open one counts.
 */
function isInDialog(target: EventTarget | null): boolean {
  const isInside = target instanceof Element && target.closest('[role="dialog"], [role="alertdialog"]') !== null
  return isInside || document.querySelector('[role="dialog"], [role="alertdialog"]') !== null
}

/*
 * Why: the arrows scroll whatever scrollable area has the focus (the verse selection panel, say), so they stay its own
 * there. The areas that hold the reader, which scroll the text itself, don't count.
 */
function isInScrollableArea(target: EventTarget | null, pane: HTMLElement | null): boolean {
  let element = target instanceof Element ? target : null
  while (element && element !== document.body && element !== document.documentElement) {
    if (!pane || !element.contains(pane)) {
      const { overflowY } = getComputedStyle(element)
      const scrolls = overflowY === 'auto' || overflowY === 'scroll'
      if (scrolls && element.scrollHeight > element.clientHeight) return true
    }
    element = element.parentElement
  }
  return false
}

function RulerHandle({
  className,
  style,
  label,
  position,
  bandTop,
  onMove,
  onMoveTo,
  lineHeight,
}: {
  className?: string
  style?: CSSProperties
  label: string
  /** The band's line within the stretch it may light, from 0, and the last one, read out by screen readers. */
  position: { readonly line: number; readonly lastLine: number; readonly text: string }
  bandTop: number
  onMove: (delta: number) => void
  onMoveTo: (top: number) => void
  lineHeight: number
}) {
  // Why: the pointer that took the handle, so a second finger or a right click can't take over or leave it stuck.
  const [dragPointerId, setDragPointerId] = useState<number | null>(null)
  // Why: where the drag began, so the band follows the pointer from there and stays under it past an edge.
  const dragStart = useRef({ y: 0, top: 0 })
  const endDrag = () => {
    setDragPointerId(null)
  }
  return (
    <span
      role="slider"
      tabIndex={0}
      aria-label={label}
      aria-orientation="vertical"
      aria-valuemin={0}
      aria-valuemax={position.lastLine}
      aria-valuenow={position.line}
      aria-valuetext={position.text}
      style={style}
      className={cn(
        'pointer-events-auto flex h-11 w-11 cursor-grab touch-none items-center justify-center outline-none focus-visible:[&>span]:ring-[3px] focus-visible:[&>span]:ring-ring/50',
        dragPointerId !== null && 'cursor-grabbing',
        className,
      )}
      onPointerDown={(event) => {
        if (dragPointerId !== null || (event.pointerType === 'mouse' && event.button !== 0)) return
        event.currentTarget.setPointerCapture(event.pointerId)
        dragStart.current = { y: event.clientY, top: bandTop }
        setDragPointerId(event.pointerId)
      }}
      onPointerMove={(event) => {
        if (dragPointerId !== event.pointerId) return
        onMoveTo(dragStart.current.top + event.clientY - dragStart.current.y)
      }}
      onPointerUp={endDrag}
      onPointerCancel={endDrag}
      onLostPointerCapture={endDrag}
      onKeyDown={(event) => {
        if (event.key === 'ArrowUp' || event.key === 'ArrowDown') {
          event.preventDefault()
          event.stopPropagation()
          onMove(event.key === 'ArrowUp' ? -lineHeight : lineHeight)
        }
      }}
    >
      <span className="flex h-9 w-5 flex-col items-center justify-center gap-[3px] rounded-md border bg-background shadow-xs">
        <span className="h-0.5 w-2 rounded-full bg-muted-foreground" />
        <span className="h-0.5 w-2 rounded-full bg-muted-foreground" />
      </span>
    </span>
  )
}

/** The band's height as a stepper: the ruler's own bar and the appearance sheet both draw it. */
export function RulerHeightStepper({
  lines,
  minLines,
  maxLines,
  onStep,
}: {
  lines: number
  minLines: number
  maxLines: number
  onStep: (delta: number) => void
}) {
  const { read: strings } = useMessages()
  return (
    <div role="group" aria-label={strings.rulerHeight} className="flex">
      <Button
        variant="outline"
        size="icon"
        className="size-8 rounded-e-none"
        aria-label={strings.rulerDecreaseHeight}
        disabled={lines <= minLines}
        onClick={() => {
          onStep(-1)
        }}
      >
        <Minus aria-hidden />
      </Button>
      <span
        aria-live="polite"
        className="-ms-px flex h-8 min-w-[4.5rem] items-center justify-center border-y px-2.5 text-sm font-medium whitespace-nowrap"
      >
        {strings.rulerLines(lines)}
      </span>
      <Button
        variant="outline"
        size="icon"
        className="-ms-px size-8 rounded-s-none"
        aria-label={strings.rulerIncreaseHeight}
        disabled={lines >= maxLines}
        onClick={() => {
          onStep(1)
        }}
      >
        <Plus aria-hidden />
      </Button>
    </div>
  )
}

/** The band's height and the way out of the ruler, floating at the bottom of a wider reading pane. */
function RulerBar({ settings, events }: { settings: ReaderSettings; events: ReadEvents }) {
  const { read: strings } = useMessages()
  return (
    <div className="pointer-events-auto flex items-center gap-1 rounded-[10px] border bg-background p-1 shadow-[0_4px_12px_rgba(0,0,0,0.12)]">
      <RulerHeightStepper
        lines={settings.rulerLines}
        minLines={settings.minRulerLines}
        maxLines={settings.maxRulerLines}
        onStep={(delta) => {
          events.handleRulerLinesStep(delta)
        }}
      />
      <Button
        variant="ghost"
        size="icon"
        className="size-8"
        aria-label={strings.rulerDismiss}
        onClick={() => {
          events.handleRulerDismissClick()
        }}
      >
        <X aria-hidden />
      </Button>
    </div>
  )
}

/**
 * The reading ruler: a band a few lines tall over the text, with the rest dimmed. The dimmed parts take no clicks, so a
 * verse under them can still be selected.
 *
 * On a phone it covers the whole screen, bars included, and carries its handle and close button; its height is set in
 * the reading appearance sheet. From the tablet up the band belongs to Scripture: it spans the reading pane under the
 * row of actions, which stays lit with the header, and a bar at the bottom of the pane sets its height and turns it
 * off. With a mouse the band follows the pointer over the text and stays where it left; a desktop has no handle. The
 * arrows move it one line and Escape turns it off, unless a field or another screen has the keys.
 */
export function ReadingRuler({
  settings,
  events,
  paneRef,
  litTopRef,
}: {
  settings: ReaderSettings
  events: ReadEvents
  paneRef: RefObject<HTMLElement | null>
  litTopRef: RefObject<HTMLElement | null>
}) {
  const { read: strings } = useMessages()
  const isWide = useMediaQuery(readerWideQuery)
  const isDesktop = useMediaQuery(DESKTOP_QUERY)
  const isTopScreen = useIsTopScreen()
  const bounds = useBounds(paneRef, litTopRef, isWide, isTopScreen)
  const [offset, setOffset] = useState<number | null>(null)
  // Why: the start is measured as the page scrolls; the band keeps the first one, so scrolling moves the text under it.
  if (offset === null && bounds) setOffset(bounds.start)
  // Why: the phone and the wider layouts place the band differently, so a change between them starts it over.
  const [offsetLayout, setOffsetLayout] = useState(isWide)
  if (offsetLayout !== isWide) {
    setOffsetLayout(isWide)
    setOffset(null)
  }
  const lineHeight = settings.fontSize * readerLineHeight
  const bandHeight = lineHeight * settings.rulerLines + BAND_EXTRA_HEIGHT
  /*
   * Why: the band stops above the verse selection panel while one shows, which would cover the phone's handle and close
   * button, and on a wider screen above the ruler's bar too, which stands on that panel.
   */
  const reserve = (isWide ? BAR_RESERVE : 0) + (bounds?.overlayHeight ?? 0)
  const barRef = useRef<HTMLDivElement>(null)

  const clampTop = useCallback(
    (top: number) => {
      if (!bounds) return top
      return clamp(top, bounds.litTop, Math.max(bounds.litTop, bounds.litBottom - reserve - bandHeight))
    },
    [bounds, reserve, bandHeight],
  )
  const bandTop = clampTop(offset ?? bounds?.start ?? 0)
  const move = useCallback(
    (delta: number) => {
      setOffset((current) => (current === null ? current : clampTop(clampTop(current) + delta)))
    },
    [clampTop],
  )
  const moveTo = useCallback(
    (top: number) => {
      setOffset(clampTop(top))
    },
    [clampTop],
  )

  useEffect(() => {
    const pane = paneRef.current
    if (!pane || !isWide || !bounds) return
    const follow = (event: PointerEvent) => {
      if (event.pointerType !== 'mouse' || event.buttons !== 0) return
      if (event.target instanceof Node && barRef.current?.contains(event.target)) return
      const isOverText = event.clientY >= bounds.litTop && event.clientY <= bounds.litBottom - reserve
      if (isOverText) setOffset(clampTop(event.clientY - bandHeight / 2))
    }
    pane.addEventListener('pointermove', follow, { passive: true })
    return () => {
      pane.removeEventListener('pointermove', follow)
    }
  }, [paneRef, isWide, bounds, reserve, bandHeight, clampTop])

  useEffect(() => {
    if (!isWide || !isTopScreen) return
    const onKeyDown = (event: KeyboardEvent) => {
      const isElsewhere = isTyping(event.target) || isInDialog(event.target)
      if (event.defaultPrevented || event.altKey || event.ctrlKey || event.metaKey || isElsewhere) return
      if (event.key === 'Escape') {
        events.handleRulerDismissClick()
      } else if (
        (event.key === 'ArrowUp' || event.key === 'ArrowDown') &&
        !isInScrollableArea(event.target, paneRef.current)
      ) {
        event.preventDefault()
        move(event.key === 'ArrowUp' ? -lineHeight : lineHeight)
      }
    }
    window.addEventListener('keydown', onKeyDown)
    return () => {
      window.removeEventListener('keydown', onKeyDown)
    }
  }, [isWide, isTopScreen, events, move, lineHeight, paneRef])

  if (!bounds) return null
  const width = bounds.right - bounds.left
  const lastLine = Math.max(0, Math.round((bounds.litBottom - reserve - bandHeight - bounds.litTop) / lineHeight))
  const line = clamp(Math.round((bandTop - bounds.litTop) / lineHeight), 0, lastLine)
  const position = { line, lastLine, text: strings.rulerPosition(line + 1, lastLine + 1) }
  const scrim = 'pointer-events-none fixed bg-black/40 dark:bg-black/60'
  return (
    <div data-testid="reading-ruler" className="pointer-events-none fixed inset-0 z-[15]">
      <div
        aria-hidden
        className={scrim}
        style={{ left: bounds.left, width, top: bounds.litTop, height: Math.max(0, bandTop - bounds.litTop) }}
      />
      <div
        aria-hidden
        className={scrim}
        style={{
          left: bounds.left,
          width,
          top: bandTop + bandHeight,
          height: Math.max(0, bounds.litBottom - bandTop - bandHeight),
        }}
      />
      {isWide ? (
        <>
          {!isDesktop && (
            // Why: at the pane's outer edge, away from the text's column.
            <RulerHandle
              className="fixed"
              style={{ left: bounds.left, top: bandTop + bandHeight / 2 - 22 }}
              label={strings.rulerHandle}
              position={position}
              bandTop={bandTop}
              onMove={move}
              onMoveTo={moveTo}
              lineHeight={lineHeight}
            />
          )}
          <div
            ref={barRef}
            className="fixed bottom-[calc(1.5rem+max(var(--bottom-overlay-height,0px),var(--reader-bar-height,0px))+var(--mini-player-height,0px))]"
            style={{ right: bounds.viewportWidth - bounds.right + 24 }}
          >
            <RulerBar settings={settings} events={events} />
          </div>
        </>
      ) : (
        // Why: as on the phone apps, the handle at the left edge and the close button at the right one, each over the
        // wider margin the text gets while the ruler is on, so neither covers a verse.
        <>
          <RulerHandle
            className="fixed left-0"
            style={{ top: bandTop + bandHeight / 2 - 22 }}
            label={strings.rulerHandle}
            position={position}
            bandTop={bandTop}
            onMove={move}
            onMoveTo={moveTo}
            lineHeight={lineHeight}
          />
          <Button
            variant="outline"
            size="icon"
            className="pointer-events-auto fixed right-1 size-8"
            style={{ top: bandTop + bandHeight / 2 - 16 }}
            aria-label={strings.rulerDismiss}
            onClick={() => {
              events.handleRulerDismissClick()
            }}
          >
            <X aria-hidden />
          </Button>
        </>
      )}
    </div>
  )
}
