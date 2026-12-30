/** Room for the handle that hangs below the phrase's last line, and some of the text after it. */
const roomBelow = 48

/** Scrolls the page just enough for the end of the selected phrase to clear what covers the window's bottom. */
export function revealSelectedPhrase(coveredHeight: number): void {
  const end = [...document.querySelectorAll('[data-selected-phrase]')].at(-1)?.getBoundingClientRect()
  if (!end) return
  const hidden = end.bottom + roomBelow - (window.innerHeight - coveredHeight)
  if (hidden <= 0) return
  const isStill = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  window.scrollBy({ top: hidden, behavior: isStill ? 'auto' : 'smooth' })
}
