import type { ReadChapterLink } from './model'

/** A place in the reader's text: the caret offset in a verse's text, as the browser gives it, not snapped to words. */
export interface VersePoint extends ReadChapterLink {
  readonly verseNumber: number
  readonly offset: number
}

/** The block of one verse, which names it; its line holds the number and the text; its text only the words. */
const verseSelector = '[data-verse]'
export const verseLineSelector = '[data-verse-line]'
export const verseTextSelector = '[data-verse-text]'
export const phraseHandleSelector = '[data-phrase-handle]'

interface Caret {
  readonly node: Node
  readonly offset: number
}

/** The page as an older browser has it, with one of the two. */
interface CaretSource {
  readonly caretPositionFromPoint?: (x: number, y: number) => { offsetNode: Node | null; offset: number } | null
  readonly caretRangeFromPoint?: (x: number, y: number) => Range | null
}

// Why: caretPositionFromPoint is the standard one, which Safari only got in 2025; caretRangeFromPoint is its older one.
function caretAt(x: number, y: number): Caret | null {
  const page = document as CaretSource
  const position = page.caretPositionFromPoint?.(x, y)
  if (position?.offsetNode) return { node: position.offsetNode, offset: position.offset }
  const range = page.caretRangeFromPoint?.(x, y)
  return range ? { node: range.startContainer, offset: range.startOffset } : null
}

function offsetInText(text: Element, caret: Caret): number {
  const before = document.createRange()
  before.selectNodeContents(text)
  // Why: a caret outside of the text is at its nearest end, also one in an element that holds it (the verse's line,
  // after the note icon), which the order of the nodes alone would put before it.
  const side = before.comparePoint(caret.node, caret.offset)
  if (side !== 0) return side > 0 ? text.textContent.length : 0
  before.setEnd(caret.node, caret.offset)
  return before.toString().length
}

// Why: the handles of the phrase cover the words around them, which are what a point there is about.
function withoutHandles<T>(read: () => T): T {
  const handles = [...document.querySelectorAll<HTMLElement>(phraseHandleSelector)]
  handles.forEach((handle) => {
    handle.style.pointerEvents = 'none'
  })
  try {
    return read()
  } finally {
    handles.forEach((handle) => {
      handle.style.pointerEvents = ''
    })
  }
}

/** Where a point of the window falls in the text; beside a verse's words, their nearest end. null off every verse. */
export function versePointAt(x: number, y: number): VersePoint | null {
  return withoutHandles(() => {
    const verse = document.elementFromPoint(x, y)?.closest<HTMLElement>(verseSelector)
    const text = verse?.querySelector(verseTextSelector)
    const caret = text ? caretAt(x, y) : null
    if (!verse || !text || !caret) return null
    return { ...verseOf(verse), offset: offsetInText(text, caret) }
  })
}

function verseOf(verse: HTMLElement): Omit<VersePoint, 'offset'> {
  return {
    bookId: verse.dataset.book ?? '',
    chapterNumber: Number(verse.dataset.chapter),
    verseNumber: Number(verse.dataset.verse),
  }
}

/** The verse an element belongs to, null outside of every verse. */
export function verseAround(element: Element): Omit<VersePoint, 'offset'> | null {
  const verse = element.closest<HTMLElement>(verseSelector)
  return verse ? verseOf(verse) : null
}
