import type { EpisodeMiniPlayerCorner, EpisodeMiniPlayerPlacement } from './model'

/*
 * Why: the episode's mini player is a small video in a corner of the window, as YouTube's is: half the room on a
 * phone, held between a size whose buttons still fit and one that doesn't cover a desktop window. The card and the
 * watch page's minimize, which lands the stage on it before it shows, both place it from here.
 */
export const MINI_VIDEO_MARGIN = 12
export const MINI_VIDEO_GAP = 8
export const DOCK_TAB_WIDTH = 28
export const DOCK_TAB_HEIGHT = 64
const MINI_VIDEO_MIN_WIDTH = 184
const MINI_VIDEO_MAX_WIDTH = 320
const MINIMIZE_MS = 350
// Why: the page fades in the first part of the flight, so the stage lands over the screen underneath.
const PAGE_FADE_SHARE = 0.4

// Why: half the room's whole width, as Android and iOS take it, within the room inside the card's margins.
export function miniVideoWidth(roomWidth: number): number {
  return Math.min(
    Math.max(roomWidth * 0.5, MINI_VIDEO_MIN_WIDTH),
    MINI_VIDEO_MAX_WIDTH,
    roomWidth - 2 * MINI_VIDEO_MARGIN,
  )
}

function cssPixels(variable: string): number {
  return parseFloat(document.documentElement.style.getPropertyValue(variable)) || 0
}

/*
 * Why: the corner the mini player last rested in, which the watch page's minimize lands on: the page's presenter
 * doesn't hold it, and the mini player hides while the page shows.
 */
let lastCorner: EpisodeMiniPlayerCorner = 'bottom_end'

export function rememberMiniVideoCorner(corner: EpisodeMiniPlayerCorner) {
  lastCorner = corner
}

/*
 * The room the video may use: beside the rail and above the phone's bottom navigation, so it never covers them.
 * clientWidth leaves out a desktop scrollbar, as the fixed slot does.
 */
export function miniVideoArea(): DOMRect {
  const left = cssPixels('--rail-width')
  const right = document.documentElement.clientWidth
  const bottom = window.innerHeight - cssPixels('--bottom-bar-height')
  return new DOMRect(left, 0, Math.max(right - left, 0), Math.max(bottom, 0))
}

// Where the video rests in its corner of the room; the end corners are the left ones in a right-to-left language.
export function miniVideoRectIn(area: DOMRect, corner: EpisodeMiniPlayerCorner, isRightToLeft: boolean): DOMRect {
  const width = miniVideoWidth(area.width)
  const height = (width * 9) / 16
  const isLeft = corner.endsWith('start') !== isRightToLeft
  const x = isLeft ? area.left + MINI_VIDEO_MARGIN : area.right - MINI_VIDEO_MARGIN - width
  const y = corner.startsWith('top') ? area.top + MINI_VIDEO_GAP : area.bottom - MINI_VIDEO_GAP - height
  return new DOMRect(x, y, width, height)
}

// Docked, the video waits just past its side, and its tab sits on the side's edge, as high as the video was.
export function dockedRectsIn(
  area: DOMRect,
  placement: EpisodeMiniPlayerPlacement,
  isRightToLeft: boolean,
): { video: DOMRect; tab: DOMRect; isOnLeft: boolean } {
  const resting = miniVideoRectIn(area, placement.corner, isRightToLeft)
  const isOnLeft = placement.corner.endsWith('start') !== isRightToLeft
  const videoX = isOnLeft ? area.left - resting.width : area.right
  const tabX = isOnLeft ? area.left : area.right - DOCK_TAB_WIDTH
  return {
    video: new DOMRect(videoX, resting.y, resting.width, resting.height),
    tab: new DOMRect(tabX, resting.y + resting.height / 2 - DOCK_TAB_HEIGHT / 2, DOCK_TAB_WIDTH, DOCK_TAB_HEIGHT),
    isOnLeft,
  }
}

// Where the mini player's video will rest once the watch page closes: in its last corner, never docked.
export function miniVideoRect(isRightToLeft: boolean): DOMRect {
  return miniVideoRectIn(miniVideoArea(), lastCorner, isRightToLeft)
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
