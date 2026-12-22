import { vi } from 'vitest'

/*
 * Why: jsdom lays nothing out, so a test points at a verse's letter by numbers instead: y is the verse's place in the
 * page, from 1, and x the offset in its text. Off the verses there (y 0), nothing is under the pointer.
 */
export function layOutVerses(): void {
  const verseAt = (y: number) => document.querySelectorAll('[data-verse]').item(y - 1) as Element | null
  document.elementFromPoint = (_x, y) => (y > 0 ? verseAt(y) : null)
  const caretRangeFromPoint = (x: number, y: number) => {
    const text = verseAt(y)?.querySelector('[data-verse-text]')
    if (!text) return null
    const nodes = document.createTreeWalker(text, NodeFilter.SHOW_TEXT)
    let left = x
    for (let node = nodes.nextNode(); node; node = nodes.nextNode()) {
      const { length } = node.textContent ?? ''
      if (left <= length) {
        const range = document.createRange()
        range.setStart(node, left)
        return range
      }
      left -= length
    }
    return null
  }
  Object.assign(document, { caretRangeFromPoint })
  // Why: the drag keeps to the column's width, which measures 0 here.
  vi.spyOn(Element.prototype, 'getBoundingClientRect').mockReturnValue(new DOMRect(-1, 0, 1000, 1000))
  Element.prototype.setPointerCapture = vi.fn()
}
