import { useEffect, useRef, type RefObject } from 'react'

import { clamp } from '@/lib/clamp'
import { isInDialog } from '@/lib/isInDialog'
import { chapterKey } from '@/lib/chapter'
import { setPhraseDragging } from '@/lib/phraseDrag'
import { phraseKeyMove } from './phraseKeys'
import type { ReadChapter, ReadEvents, ReadPhraseSelection } from './model'
import {
  phraseHandleSelector,
  verseAround,
  verseLineSelector,
  versePointAt,
  verseTextSelector,
  type VersePoint,
} from './versePosition'

const holdMillis = 450
/** How far a pressed mouse goes before it drags, and how far a finger may tremble while it holds. */
const mouseSlop = 4
const touchSlop = 10

interface Press {
  readonly pointerId: number
  readonly isMouse: boolean
  readonly x: number
  readonly y: number
  /** Where the words the press is about are from the pointer: a handle is grabbed beside the line it moves on. */
  readonly offsetX: number
  readonly offsetY: number
  /** The handle being moved, null for a press on the text. */
  readonly handle: 'start' | 'end' | null
  readonly start: VersePoint
  readonly target: EventTarget | null
  isHeld: boolean
  isDragging: boolean
  lastX: number
  lastY: number
  lastEnd: VersePoint | null
}

function isSamePoint(a: VersePoint, b: VersePoint): boolean {
  return a.verseNumber === b.verseNumber && a.offset === b.offset && chapterKey(a) === chapterKey(b)
}

function isEditing(): boolean {
  const active = document.activeElement
  return active instanceof HTMLInputElement || active instanceof HTMLTextAreaElement
}

/** The end of the phrase a handle moves: the middle of the line it is on. */
function handleAnchor(handle: Element, isStart: boolean): { x: number; y: number } | null {
  const rects = handle.closest('[data-selected-phrase]')?.getClientRects()
  const rect = rects?.[isStart ? 0 : rects.length - 1]
  if (!rect) return null
  return { x: isStart ? rect.left + 1 : rect.right - 1, y: (rect.top + rect.bottom) / 2 }
}

/*
 * Why: selecting a phrase, by a drag of the mouse, a finger that holds a word (and may go on dragging), the handles a
 * touch screen shows, or Shift with the arrows on a focused verse. It only reports where the pointer is in the text: the
 * shared ViewModel snaps it to words and holds the phrase, which the reader draws.
 *
 * The browser's own selection stays out of the verses while a pointer selects, since two selections would disagree: a
 * press on a verse doesn't start one, and clears the one there was. It still works from outside of the verses, from
 * the keyboard (Select All, caret browsing) and in every other text of the page, and it wins on a copy; without one,
 * the keyboard's copy takes the phrase. On a touch screen the verses can't be selected by the browser at all, whose
 * handles and menu would come over the reader's.
 *
 * The listeners are the page's own rather than React's: React's touchmove can't stop the scroll, and a press goes on
 * after the element under it is drawn again.
 */
export function usePhraseGestures(
  textRef: RefObject<HTMLElement | null>,
  chapters: readonly ReadChapter[],
  phraseSelection: ReadPhraseSelection | null | undefined,
  events: ReadEvents,
  /** False while another screen covers the reader, which stays in the page below it. */
  isTopScreen: boolean,
): void {
  const current = useRef({ chapters, phraseSelection, events, isTopScreen })
  useEffect(() => {
    current.current = { chapters, phraseSelection, events, isTopScreen }
  })
  useEffect(() => {
    const text = textRef.current
    if (!text) return
    let press: Press | null = null
    let holdTimer = 0
    // Why: the click that ends a drag or a hold is part of it, not a click on the word under it.
    let isClickSpent = false
    // Why: the first click may open the panel beside the text, which moves the words from under the second one: that
    // one means the word of the first, wherever it lands.
    let clicked: VersePoint | null = null

    const pointAt = (x: number, y: number): VersePoint | null => {
      // Why: a drag beside the column goes on along its lines, all of which are as wide as the first.
      const column = text.querySelector(verseLineSelector)?.getBoundingClientRect()
      return versePointAt(column ? clamp(x, column.left + 1, column.right - 1) : x, y)
    }

    const capture = (pointerId: number) => {
      try {
        text.setPointerCapture(pointerId)
      } catch {
        // Why: it throws for a pointer that just left; the window hears the end of the press all the same.
      }
    }

    const stopScroll = (event: Event) => {
      if (press && (press.isHeld || press.handle) && event.cancelable) event.preventDefault()
    }

    const endPress = () => {
      if (!press) return
      window.clearTimeout(holdTimer)
      press.target?.removeEventListener('touchmove', stopScroll)
      // Why: nor is a tap on a handle a click on the word it covers. A drag that never left the letter it began at
      // reported nothing, so its click is still the click on that word.
      const hasDragged = press.isDragging && press.lastEnd !== press.start
      if (press.isHeld || hasDragged || press.handle) isClickSpent = true
      press = null
      setPhraseDragging(false)
    }

    const report = (active: Press) => {
      const end = pointAt(active.lastX + active.offsetX, active.lastY + active.offsetY)
      if (!end || chapterKey(end) !== chapterKey(active.start)) return
      if (active.lastEnd && isSamePoint(active.lastEnd, end)) return
      const { events: sender } = current.current
      const { bookId, chapterNumber } = active.start
      active.lastEnd = end
      if (active.handle) {
        sender.handlePhraseHandleMove(bookId, chapterNumber, active.handle === 'start', end.verseNumber, end.offset)
      } else {
        sender.handlePhraseDrag(
          bookId,
          chapterNumber,
          active.start.verseNumber,
          active.start.offset,
          end.verseNumber,
          end.offset,
        )
      }
    }

    const onPointerDown = (event: PointerEvent) => {
      if (!event.isPrimary || event.button !== 0 || !(event.target instanceof Element)) return
      endPress()
      // Why: a Ctrl+click opens the menu on a Mac.
      if (event.ctrlKey) return
      isClickSpent = false
      const handle = event.target.closest<HTMLElement>(phraseHandleSelector)
      if (!handle && (event.target.closest('button') || !event.target.closest(verseLineSelector))) return
      const isStart = handle?.dataset.phraseHandle === 'start'
      const anchor = handle ? handleAnchor(handle, isStart) : { x: event.clientX, y: event.clientY }
      const start = anchor && pointAt(anchor.x, anchor.y)
      if (!start) return
      const pressed: Press = {
        pointerId: event.pointerId,
        isMouse: event.pointerType === 'mouse',
        x: event.clientX,
        y: event.clientY,
        offsetX: anchor.x - event.clientX,
        offsetY: anchor.y - event.clientY,
        handle: handle ? (isStart ? 'start' : 'end') : null,
        start,
        target: event.target,
        isHeld: false,
        isDragging: false,
        lastX: event.clientX,
        lastY: event.clientY,
        lastEnd: start,
      }
      press = pressed
      if (pressed.isMouse) return
      // Why: a finger's touchmoves go to the element it first touched, even once drawing the phrase takes it off the page.
      event.target.addEventListener('touchmove', stopScroll, { passive: false })
      if (handle) return
      holdTimer = window.setTimeout(() => {
        if (press !== pressed) return
        pressed.isHeld = true
        setPhraseDragging(true)
        // Why: the pointer goes on being heard here after the word under it is drawn again.
        capture(pressed.pointerId)
        current.current.events.handleVerseTextHold(start.bookId, start.chapterNumber, start.verseNumber, start.offset)
      }, holdMillis)
    }

    const onPointerMove = (event: PointerEvent) => {
      if (press?.pointerId !== event.pointerId) return
      if (press.isMouse && event.buttons === 0) {
        // Why: the button was let go where the page didn't hear it, as in the browser's menu a Ctrl+click opens.
        endPress()
        return
      }
      press.lastX = event.clientX
      press.lastY = event.clientY
      if (!press.isDragging) {
        const distance = Math.hypot(event.clientX - press.x, event.clientY - press.y)
        const canDrag = press.isMouse || press.isHeld || press.handle !== null
        if (distance <= (canDrag ? mouseSlop : touchSlop)) return
        if (!canDrag) {
          // Why: a finger that moves before it held a word scrolls the page.
          endPress()
          return
        }
        press.isDragging = true
        if (press.handle) capture(press.pointerId)
        setPhraseDragging(true)
      }
      report(press)
    }

    const onPointerEnd = (event: PointerEvent) => {
      if (press?.pointerId === event.pointerId) endPress()
    }

    // Why: the wheel moves the text under a mouse that keeps dragging, which is how a phrase goes past the window.
    const onScroll = () => {
      if (press?.isDragging) report(press)
    }

    const onMouseDown = (event: MouseEvent) => {
      if (event.button !== 0 || !(event.target instanceof Element)) return
      const line = event.target.closest(verseLineSelector)
      if (!line || event.target.closest('button')) return
      event.preventDefault()
      window.getSelection()?.removeAllRanges()
      // Why: keeping the browser's selection away also keeps the focus where it was, so the verse takes it here, without
      // the ring a keyboard's focus has.
      line.querySelector<HTMLElement>('[role="button"]')?.focus({ preventScroll: true, focusVisible: false })
    }

    const onClick = (event: MouseEvent) => {
      if (!isClickSpent || event.detail === 0) return
      isClickSpent = false
      event.preventDefault()
      event.stopPropagation()
    }

    const onAnyClick = (event: MouseEvent) => {
      if (event.detail !== 1) return
      const isOnText = event.target instanceof Element && event.target.closest(verseTextSelector) !== null
      clicked = isOnText && !isClickSpent ? pointAt(event.clientX, event.clientY) : null
    }

    const onDoubleClick = () => {
      if (!clicked) return
      const { bookId, chapterNumber, verseNumber, offset } = clicked
      current.current.events.handleVerseTextHold(bookId, chapterNumber, verseNumber, offset)
    }

    // Why: a finger's long press would open the browser's menu over the word it selects.
    const onContextMenu = (event: MouseEvent) => {
      if (press && !press.isMouse) event.preventDefault()
    }

    const onKeyDown = (event: KeyboardEvent) => {
      const isForward = event.key === 'ArrowRight'
      if (!event.shiftKey || event.ctrlKey || event.metaKey || (!isForward && event.key !== 'ArrowLeft')) return
      const verse = event.target instanceof Element ? verseAround(event.target) : null
      const { chapters: shown, phraseSelection: selection, events: sender } = current.current
      const chapter = verse && shown.find((candidate) => chapterKey(candidate) === chapterKey(verse))
      if (!chapter) return
      event.preventDefault()
      const move = phraseKeyMove(chapter, verse.verseNumber, selection, { isStart: event.altKey, isForward })
      if (!move) return
      const { bookId, chapterNumber, verseNumber, offset } = move.point
      if (move.kind === 'open') sender.handleVerseTextHold(bookId, chapterNumber, verseNumber, offset)
      else sender.handlePhraseHandleMove(bookId, chapterNumber, move.isStart, verseNumber, offset)
    }

    const quoteToCopy = (target: EventTarget | null): string | null => {
      // Why: a copy asked from another screen or a dialog over the reader is about what is there.
      if (!current.current.isTopScreen || isInDialog(target)) return null
      const selection = window.getSelection()
      if (isEditing() || (selection && !selection.isCollapsed)) return null
      return current.current.phraseSelection?.quote ?? null
    }
    const onCopy = (event: ClipboardEvent) => {
      const quote = quoteToCopy(event.target)
      if (quote === null || event.defaultPrevented) return
      event.clipboardData?.setData('text/plain', quote)
      event.preventDefault()
    }
    // Why: Safari sends no copy with nothing selected by the browser unless this says there is something to copy.
    const onBeforeCopy = (event: Event) => {
      if (quoteToCopy(event.target) !== null) event.preventDefault()
    }

    text.addEventListener('pointerdown', onPointerDown)
    text.addEventListener('mousedown', onMouseDown)
    text.addEventListener('click', onClick, { capture: true })
    text.addEventListener('contextmenu', onContextMenu)
    text.addEventListener('keydown', onKeyDown)
    // Why: the browser only waits for a touchmove listener that can stop the scroll if one was there as the finger landed.
    text.addEventListener('touchmove', stopScroll, { passive: false })
    window.addEventListener('pointermove', onPointerMove)
    window.addEventListener('pointerup', onPointerEnd)
    window.addEventListener('pointercancel', onPointerEnd)
    window.addEventListener('blur', endPress)
    window.addEventListener('scroll', onScroll, { passive: true })
    window.addEventListener('click', onAnyClick, { capture: true })
    window.addEventListener('dblclick', onDoubleClick)
    document.addEventListener('copy', onCopy)
    document.addEventListener('beforecopy', onBeforeCopy)
    return () => {
      endPress()
      text.removeEventListener('pointerdown', onPointerDown)
      text.removeEventListener('mousedown', onMouseDown)
      text.removeEventListener('click', onClick, { capture: true })
      text.removeEventListener('contextmenu', onContextMenu)
      text.removeEventListener('keydown', onKeyDown)
      text.removeEventListener('touchmove', stopScroll)
      window.removeEventListener('pointermove', onPointerMove)
      window.removeEventListener('pointerup', onPointerEnd)
      window.removeEventListener('pointercancel', onPointerEnd)
      window.removeEventListener('blur', endPress)
      window.removeEventListener('scroll', onScroll)
      window.removeEventListener('click', onAnyClick, { capture: true })
      window.removeEventListener('dblclick', onDoubleClick)
      document.removeEventListener('copy', onCopy)
      document.removeEventListener('beforecopy', onBeforeCopy)
    }
  }, [textRef])
}
