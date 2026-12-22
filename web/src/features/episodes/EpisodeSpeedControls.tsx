import { Minus, Plus } from 'lucide-react'
import { useRef, useState, type ReactNode } from 'react'

import { useMessages } from '@/i18n/I18nProvider'
import { useRangeCommit } from '@/lib/useRangeCommit'
import { cn } from '@/lib/utils'
import type { EpisodePlayer, EpisodePlayerEvents } from './model'
import { useSpeedNumber } from './usePlayerText'

const NORMAL_SPEED = 1

function StepButton({
  label,
  target,
  onStep,
  children,
}: {
  label: string
  target: number | null | undefined
  onStep: (speed: number) => void
  children: ReactNode
}) {
  return (
    <button
      type="button"
      aria-label={label}
      disabled={target == null}
      className="flex size-9 shrink-0 items-center justify-center rounded-full bg-muted outline-none hover:bg-muted/70 focus-visible:ring-[3px] focus-visible:ring-ring/50 disabled:opacity-40"
      onClick={() => {
        if (target != null) onStep(target)
      }}
    >
      {children}
    </button>
  )
}

/*
 * Why: the speed on top, − a slider and + below it, then the suggested speeds, as the other platforms draw it. − and +
 * send the neighbour step the state holds, and the slider sends its speed once it is let go, while the speed on top
 * follows it. The panel stays open, so the person can try a few.
 */
export function EpisodeSpeedControls({ player, events }: { player: EpisodePlayer; events: EpisodePlayerEvents }) {
  const { episodePlayer: strings } = useMessages()
  const valueNumber = useSpeedNumber(2)
  const presetNumber = useSpeedNumber(1)
  /*
   * Why: a drag belongs to the speed it started from, so it shows until the speed it sent arrives, without flicking back.
   * Once another speed arrives it is dropped, so coming back later to the speed it started from doesn't show it again.
   */
  const [drag, setDrag] = useState<{ from: number; speed: number } | null>(null)
  if (drag !== null && drag.from !== player.speed) setDrag(null)
  const draggedSpeed = drag?.from === player.speed ? drag.speed : null
  const shownSpeed = draggedSpeed ?? player.speed
  const inputRef = useRef<HTMLInputElement>(null)
  useRangeCommit(inputRef, (speed) => {
    if (speed !== player.speed) events.handleSpeedChange(speed, 'slider')
  })
  const step = (speed: number) => {
    events.handleSpeedChange(speed, 'step')
  }
  const shownText = strings.speedValue(valueNumber(shownSpeed))
  return (
    <div className="flex flex-col gap-2.5">
      <span aria-live="polite" className="self-center text-base leading-7 font-semibold tabular-nums">
        {shownText}
      </span>
      <div className="flex items-center gap-2.5">
        <StepButton label={strings.speedSlower} target={player.speedSlower} onStep={step}>
          <Minus aria-hidden className="size-4" />
        </StepButton>
        <input
          ref={inputRef}
          type="range"
          // Why: on a phone the panel is a drawer, which a thumb dragged a little downwards would pull closed.
          data-vaul-no-drag
          aria-label={strings.speed}
          aria-valuetext={shownText}
          className="h-7 min-w-0 flex-1 accent-primary"
          min={player.speedMin}
          max={player.speedMax}
          step={player.speedStep}
          value={shownSpeed}
          onChange={(event) => {
            setDrag({ from: player.speed, speed: Number(event.target.value) })
          }}
        />
        <StepButton label={strings.speedFaster} target={player.speedFaster} onStep={step}>
          <Plus aria-hidden className="size-4" />
        </StepButton>
      </div>
      <div role="radiogroup" aria-label={strings.speed} className="grid grid-cols-6 gap-1">
        {player.speedPresets.map((preset) => {
          // Why: the range lands on float steps, so a dragged speed matches a suggestion within half a step.
          const isSelected = Math.abs(preset - shownSpeed) < player.speedStep / 2
          const isNormal = preset === NORMAL_SPEED
          const label = strings.speedValue(presetNumber(preset))
          return (
            <span key={preset} className="flex flex-col items-center gap-1.5">
              <button
                type="button"
                role="radio"
                aria-checked={isSelected}
                aria-label={isNormal ? strings.speedNormalValue(presetNumber(preset)) : label}
                className={cn(
                  'h-[30px] w-full rounded-lg text-sm font-semibold tabular-nums outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50',
                  isSelected ? 'bg-muted' : 'border border-border bg-background hover:bg-muted/60',
                )}
                onClick={() => {
                  events.handleSpeedChange(preset, 'preset')
                }}
              >
                {presetNumber(preset)}
              </button>
              <span aria-hidden className="h-4 text-xs leading-4 text-muted-foreground">
                {isNormal ? strings.speedNormal : ''}
              </span>
            </span>
          )
        })}
      </div>
    </div>
  )
}
