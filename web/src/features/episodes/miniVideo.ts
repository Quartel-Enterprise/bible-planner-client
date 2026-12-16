/*
 * Why: the episode's mini player is a small video at the end of the window, as YouTube's is: half the room on a phone,
 * held between a size whose buttons still fit and one that doesn't cover a desktop window. The card and the watch page's
 * minimize, which lands the stage on it before it shows, both place it from here.
 */
export const MINI_VIDEO_MARGIN = 12
export const MINI_VIDEO_BOTTOM_GAP = 8
const MINI_VIDEO_MIN_WIDTH = 184
const MINI_VIDEO_MAX_WIDTH = 320
const MINIMIZE_MS = 350
// Why: the page fades in the first part of the flight, so the stage lands over the screen underneath.
const PAGE_FADE_SHARE = 0.4

// Why: half the slot's whole width, as Android and iOS take it, within the room inside the card's margins.
function miniVideoWidth(slotWidth: number): number {
  return Math.min(
    Math.max(slotWidth * 0.5, MINI_VIDEO_MIN_WIDTH),
    MINI_VIDEO_MAX_WIDTH,
    slotWidth - 2 * MINI_VIDEO_MARGIN,
  )
}

function cssPixels(variable: string): number {
  return parseFloat(document.documentElement.style.getPropertyValue(variable)) || 0
}

/*
 * Where the mini player's video will rest: beside the rail, above the phone's bottom navigation, at the end edge. The
 * card's CSS width (EpisodeMiniPlayer) is the same formula; clientWidth leaves out a desktop scrollbar, as the fixed
 * slot does.
 */
export function miniVideoRect(isRightToLeft: boolean): DOMRect {
  const left = cssPixels('--rail-width')
  const viewportWidth = document.documentElement.clientWidth
  const width = miniVideoWidth(viewportWidth - left)
  const height = (width * 9) / 16
  const bottom = window.innerHeight - cssPixels('--bottom-bar-height') - MINI_VIDEO_BOTTOM_GAP
  const x = isRightToLeft ? left + MINI_VIDEO_MARGIN : viewportWidth - MINI_VIDEO_MARGIN - width
  return new DOMRect(x, bottom - height, width, height)
}

/*
 * Why: minimizing shrinks the stage's picture into where the mini player will play it while the rest of the page
 * fades, as the apps do, rather than the page vanishing at once. A copy of the picture flies, in a layer of its own over
 * the app, so no scrolling box clips it; then the page closes and the mini player shows under the copy, which goes.
 * With reduced motion, or no stage to fly, it closes at once.
 */
export function minimizeIntoMiniPlayer(stage: HTMLElement | null, page: HTMLElement | null, close: () => void) {
  const isMotionReduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  const from = stage?.getBoundingClientRect()
  if (!stage || !from || from.width === 0 || isMotionReduced || typeof stage.animate !== 'function') {
    close()
    return
  }
  const to = miniVideoRect(getComputedStyle(stage).direction === 'rtl')
  const flying = stage.cloneNode(true) as HTMLElement
  flying.setAttribute('aria-hidden', 'true')
  Object.assign(flying.style, {
    position: 'fixed',
    left: `${String(from.left)}px`,
    top: `${String(from.top)}px`,
    width: `${String(from.width)}px`,
    height: `${String(from.height)}px`,
    margin: '0',
    zIndex: '60',
    overflow: 'hidden',
    pointerEvents: 'none',
    transformOrigin: '0 0',
  })
  document.body.appendChild(flying)
  const scale = to.width / from.width
  const flight = flying.animate(
    [
      { transform: 'none', borderRadius: '0px', opacity: 1 },
      {
        transform: `translate(${String(to.left - from.left)}px, ${String(to.top - from.top)}px) scale(${String(scale)})`,
        borderRadius: `${String(12 / scale)}px`,
        opacity: 1,
        offset: 0.9,
      },
      {
        transform: `translate(${String(to.left - from.left)}px, ${String(to.top - from.top)}px) scale(${String(scale)})`,
        borderRadius: `${String(12 / scale)}px`,
        opacity: 0,
      },
    ],
    { duration: MINIMIZE_MS, easing: 'cubic-bezier(0.2, 0, 0, 1)', fill: 'forwards' },
  )
  // Why: the page closes once the flight ends, so meanwhile it takes no clicks or focus that act on a leaving page.
  page?.setAttribute('inert', '')
  page?.animate([{ opacity: 1 }, { opacity: 0 }], {
    duration: MINIMIZE_MS * PAGE_FADE_SHARE,
    fill: 'forwards',
  })
  let isClosed = false
  const finish = () => {
    if (isClosed) return
    isClosed = true
    close()
    // Why: a frame later, once the mini player has drawn under it.
    requestAnimationFrame(() => {
      flying.remove()
    })
  }
  flight.onfinish = finish
  flight.oncancel = finish
}
