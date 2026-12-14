import { memo, useEffect, useId, useMemo, useRef } from 'react'

import { useMessages } from '@/i18n/I18nProvider'
import { cn } from '@/lib/utils'
import type { EpisodePlayerEvents, EpisodeTranscriptLine } from './model'
import { clock } from './playerFormat'

/** How long after the person scrolls the transcript themselves it goes back to following the speech. */
const MANUAL_SCROLL_FOLLOW_PAUSE_MS = 4000

/** The keys that scroll the focused list, as the wheel and a swipe do. */
const SCROLL_KEYS: ReadonlySet<string> = new Set(['ArrowUp', 'ArrowDown', 'PageUp', 'PageDown', 'Home', 'End'])

/** Each speaker's place in the order they first speak, so each voice keeps its own color. */
function speakerOrderOf(lines: readonly EpisodeTranscriptLine[]): ReadonlyMap<string, number> {
  const order = new Map<string, number>()
  for (const line of lines) {
    if (!order.has(line.speakerId)) order.set(line.speakerId, order.size)
  }
  return order
}

/**
 * The episode's lines, following the one being spoken with the one before it in view as context. A click on a line
 * jumps to it. A person scrolling the transcript reads on: it follows the speech again a few seconds after they stop.
 * Memoized: the player renders ten times a second while it plays, and the lines only change with the timeline.
 */
export const EpisodePlayerTranscript = memo(function EpisodePlayerTranscript({
  lines,
  currentLineNumber,
  events,
  className,
}: {
  lines: readonly EpisodeTranscriptLine[]
  currentLineNumber: number | null | undefined
  events: EpisodePlayerEvents
  className?: string
}) {
  const { episodePlayer: strings } = useMessages()
  const titleId = useId()
  const listRef = useRef<HTMLOListElement>(null)
  const followPausedUntil = useRef(0)
  const speakerOrder = useMemo(() => speakerOrderOf(lines), [lines])
  const pauseFollowing = () => {
    followPausedUntil.current = performance.now() + MANUAL_SCROLL_FOLLOW_PAUSE_MS
  }
  useEffect(() => {
    const list = listRef.current
    if (!list || currentLineNumber == null || performance.now() < followPausedUntil.current) return
    const index = lines.findIndex((line) => line.number === currentLineNumber)
    if (index < 0) return
    // Why: the line before the current one stays in view as context; the first line keeps the hint above it.
    const target = index > 0 ? list.querySelector<HTMLElement>(`[data-line="${String(lines[index - 1]?.number)}"]`) : null
    // Why: the list is positioned, so it is its lines' offset parent and their offsetTop is already within it.
    const top = target?.offsetTop ?? 0
    if (typeof list.scrollTo === 'function') list.scrollTo({ top, behavior: 'smooth' })
  }, [currentLineNumber, lines])
  return (
    <section aria-labelledby={titleId} className={cn('flex min-h-0 flex-col gap-2', className)}>
      <h2 id={titleId} className="sr-only">
        {strings.transcript}
      </h2>
      <p className="text-xs text-muted-foreground">{strings.transcriptHint}</p>
      <ol
        ref={listRef}
        className="relative flex min-h-0 flex-1 flex-col gap-1 overflow-y-auto"
        onWheel={pauseFollowing}
        onTouchMove={pauseFollowing}
        onPointerDown={(event) => {
          // Why: a press on the list itself, not on a line, is its scrollbar being dragged.
          if (event.target === event.currentTarget) pauseFollowing()
        }}
        onKeyDown={(event) => {
          if (SCROLL_KEYS.has(event.key)) pauseFollowing()
        }}
      >
        {lines.map((line) => {
          const isCurrent = line.number === currentLineNumber
          const isFirstVoice = (speakerOrder.get(line.speakerId) ?? 0) % 2 === 0
          return (
            <li key={line.number} data-line={line.number}>
              <button
                type="button"
                aria-current={isCurrent ? 'true' : undefined}
                className={cn(
                  'flex w-full flex-col gap-0.5 rounded-xl px-3 py-2 text-left outline-none hover:bg-accent/50 focus-visible:ring-[3px] focus-visible:ring-ring/50',
                  isCurrent && 'bg-primary/14 hover:bg-primary/18',
                )}
                onClick={() => {
                  events.handleTranscriptLineClick(line.number)
                }}
              >
                <span className="flex items-center gap-2">
                  <span
                    className={cn(
                      'text-sm font-semibold',
                      isFirstVoice ? 'text-primary' : 'text-orange-700 dark:text-orange-400',
                    )}
                  >
                    {line.speakerName}
                  </span>
                  <span className="text-xs text-muted-foreground tabular-nums">{clock(line.startSeconds)}</span>
                </span>
                <span className={cn(isCurrent && 'font-semibold')}>{line.text}</span>
              </button>
            </li>
          )
        })}
      </ol>
    </section>
  )
})
