import { useRef, useState, type MouseEvent, type PointerEvent } from 'react'

/** How far the video is dragged from its place, in CSS pixels, and how fast it moved when let go (pixels a second). */
export interface MiniVideoOffset {
  readonly x: number
  readonly y: number
  readonly velocityX: number
  readonly velocityY: number
}

interface Gesture {
  readonly pointerId: number
  readonly startX: number
  readonly startY: number
  isDragging: boolean
  samples: { t: number; x: number; y: number }[]
}

// Why: past this the press is a drag, not a click, as the system's touch slop.
const DRAG_SLOP = 6
// Why: the speed of the last moments of the drag, as a fling carries on.
const VELOCITY_WINDOW_MS = 100

function velocityOf(samples: Gesture['samples']): { x: number; y: number } {
  const last = samples.at(-1)
  const first = samples.find((sample) => last && last.t - sample.t <= VELOCITY_WINDOW_MS)
  if (!last || !first || last.t === first.t) return { x: 0, y: 0 }
  const seconds = (last.t - first.t) / 1000
  return { x: (last.x - first.x) / seconds, y: (last.y - first.y) / seconds }
}

/*
 * Why: the mini player's video and its docked tab move under the mouse or a finger. A press that moves past the slop
 * drags, and the click that follows its release is swallowed, so letting go never opens the player or presses a button
 * under the pointer; a press that stays is a click, which the card's buttons keep.
 */
export function useMiniVideoDrag(onRelease: (offset: MiniVideoOffset) => void) {
  const gesture = useRef<Gesture | null>(null)
  const swallowsClick = useRef(false)
  const [offset, setOffset] = useState<MiniVideoOffset | null>(null)

  const end = (event: PointerEvent, isCancelled: boolean) => {
    const current = gesture.current
    if (current?.pointerId !== event.pointerId) return
    gesture.current = null
    if (!current.isDragging) return
    swallowsClick.current = !isCancelled
    // Why: a pointer held still sends no moves, so the release counts where it rests, or a stop would still fling.
    current.samples.push({ t: event.timeStamp, x: event.clientX, y: event.clientY })
    const velocity = isCancelled ? { x: 0, y: 0 } : velocityOf(current.samples)
    setOffset(null)
    onRelease({
      x: event.clientX - current.startX,
      y: event.clientY - current.startY,
      velocityX: velocity.x,
      velocityY: velocity.y,
    })
  }

  return {
    offset,
    handlers: {
      onPointerDown: (event: PointerEvent) => {
        if (event.button !== 0) return
        swallowsClick.current = false
        gesture.current = {
          pointerId: event.pointerId,
          startX: event.clientX,
          startY: event.clientY,
          isDragging: false,
          samples: [{ t: event.timeStamp, x: event.clientX, y: event.clientY }],
        }
      },
      onPointerMove: (event: PointerEvent<HTMLElement>) => {
        const current = gesture.current
        if (current?.pointerId !== event.pointerId) return
        const x = event.clientX - current.startX
        const y = event.clientY - current.startY
        if (!current.isDragging) {
          if (Math.hypot(x, y) < DRAG_SLOP) return
          current.isDragging = true
          // Why: jsdom has no pointer capture; a browser keeps the drag on the card when the pointer outruns it.
          const target: Partial<Pick<HTMLElement, 'setPointerCapture'>> = event.currentTarget
          target.setPointerCapture?.(event.pointerId)
        }
        current.samples.push({ t: event.timeStamp, x: event.clientX, y: event.clientY })
        setOffset({ x, y, velocityX: 0, velocityY: 0 })
      },
      onPointerUp: (event: PointerEvent) => {
        end(event, false)
      },
      onPointerCancel: (event: PointerEvent) => {
        end(event, true)
      },
      onClickCapture: (event: MouseEvent) => {
        if (!swallowsClick.current) return
        swallowsClick.current = false
        event.stopPropagation()
        event.preventDefault()
      },
    },
  }
}
