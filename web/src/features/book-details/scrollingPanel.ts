/**
 * The panel the element scrolls in, or null where that is the window. Beside the books the page is in a panel that
 * scrolls on its own, and the window's scroll is then the books'.
 */
export function scrollingPanelOf(element: Element): Element | null {
  for (let parent = element.parentElement; parent && parent !== document.body; parent = parent.parentElement) {
    if (['auto', 'scroll'].includes(getComputedStyle(parent).overflowY)) return parent
  }
  return null
}
