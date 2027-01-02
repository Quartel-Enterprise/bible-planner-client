import { useCallback, useEffect, useId, useRef, useState, type ReactNode } from 'react'

import { useRangeCommit } from '@/lib/useRangeCommit'
import type { SkipRun } from '@/lib/useSkipRun'
import { cn } from '@/lib/utils'
import { SkipBubble } from './SkipBubble'

/** How long after the pointer lets go of the slider a drag that committed no change lets go of its value. */
const RELEASE_DELAY_MS = 300

interface Props {
  /** The slider's accessible name. */
  label: string
  /** Where the playback is, from 0 to max. */
  value: number
  max: number
  isDisabled: boolean
  /** What is playing (a chapter, an episode): a drag belongs to it, so a new one lets go of the dragged value. */
  resetKey: string
  /** The value a screen reader says, for the value shown (the dragged one while dragging). */
  valueText: (shown: number) => string
  onSeek: (value: number) => void
  className?: string
  /** The seconds the keys are skipping, shown in the thumb's place until they stop. */
  skipRun?: SkipRun | null
  /** Classes for what shows them, such as the color of a bar that isn't the primary's. */
  skipRunClassName?: string
  /** Classes for the range input itself, such as a thinner bar along a video's edge. */
  inputClassName?: string
  /** What shows under the slider (the times), for the value shown. */
  children: (shown: number) => ReactNode
}

/*
 * Why: a player's position follows the playback, except while the person drags it: the drag keeps its value, and the
 * seek is sent once it is let go (the input's change event), so playback doesn't pull the thumb back mid-drag nor seek
 * on every step. Home and End commit right away; the left and right arrows are the player's own skip (see isKeyOwned).
 */
export function SeekSlider({
  label,
  value,
  max,
  isDisabled,
  resetKey,
  valueText,
  onSeek,
  className,
  skipRun = null,
  skipRunClassName,
  inputClassName,
  children,
}: Props) {
  const inputId = useId()
  const inputRef = useRef<HTMLInputElement>(null)
  const [dragged, setDragged] = useState<number | null>(null)
  const releaseTimer = useRef<number | null>(null)
  const cancelRelease = useCallback(() => {
    if (releaseTimer.current !== null) window.clearTimeout(releaseTimer.current)
    releaseTimer.current = null
  }, [])
  useEffect(() => cancelRelease, [cancelRelease])
  useRangeCommit(inputRef, (committed) => {
    cancelRelease()
    onSeek(committed)
    setDragged(null)
  })
  // Why: a drag the browser commits no change for (back where it started, cancelled) or that what plays outlives lets
  // go of its value, so the slider follows the playback again.
  const [draggedKey, setDraggedKey] = useState(resetKey)
  if (dragged !== null && (isDisabled || draggedKey !== resetKey)) setDragged(null)
  if (draggedKey !== resetKey) setDraggedKey(resetKey)
  /*
   * Why: a moment after letting go, so the change event, which follows and seeks, still reads the dragged value. A new
   * drag or the seek cancels it, so a late timer never drops the value of a drag that started again.
   */
  const release = () => {
    cancelRelease()
    releaseTimer.current = window.setTimeout(() => {
      releaseTimer.current = null
      setDragged(null)
    }, RELEASE_DELAY_MS)
  }
  const shown = dragged ?? value
  return (
    <div className={cn('flex flex-col gap-1.5', className)}>
      <label htmlFor={inputId} className="sr-only">
        {label}
      </label>
      <div className="relative flex">
        <input
          ref={inputRef}
          id={inputId}
          type="range"
          data-seek-slider
          min={0}
          max={max}
          value={shown}
          disabled={isDisabled}
          aria-valuetext={valueText(shown)}
          className={cn('h-2 w-full cursor-pointer accent-primary disabled:cursor-default', inputClassName)}
          onChange={(event) => {
            cancelRelease()
            setDragged(Number(event.target.value))
          }}
          onPointerUp={release}
          onPointerCancel={release}
          onBlur={release}
        />
        {skipRun !== null && (
          <SkipBubble run={skipRun} fraction={max > 0 ? shown / max : 0} className={skipRunClassName} />
        )}
      </div>
      {children(shown)}
    </div>
  )
}
