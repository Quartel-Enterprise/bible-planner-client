import { AudioLines, ChevronDown } from 'lucide-react'

import { Collapsible, CollapsibleContent, CollapsibleTrigger } from '@/components/ui/collapsible'
import { useMessages } from '@/i18n/I18nProvider'
import { cn } from '@/lib/utils'
import type { EpisodePlayer, EpisodePlayerEvents } from './model'
import { clock } from './playerFormat'

/**
 * "In this episode": the episode's named parts under its actions, closed until opened so the series stays in view. A
 * click on a part plays from its start; the part playing is filled, as the transcript's current line is. Left out for an
 * episode whose file names no parts.
 */
export function EpisodeWatchParts({ player, events }: { player: EpisodePlayer; events: EpisodePlayerEvents }) {
  const { episodePlayer: strings } = useMessages()
  if (player.timelineParts.length === 0) return null
  return (
    <Collapsible
      // Why: another episode starts with the section closed.
      key={player.episodeNumber}
      className="rounded-xl border bg-card"
      onOpenChange={(isOpen) => {
        events.handleTimelinePartsToggle(isOpen)
      }}
    >
      <CollapsibleTrigger className="group flex min-h-12 w-full items-center gap-2.5 rounded-xl px-4 text-left text-sm font-semibold outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50">
        <span className="flex-1">{strings.parts}</span>
        <ChevronDown
          aria-hidden
          className="size-5 text-muted-foreground transition-transform group-data-[state=open]:rotate-180"
        />
      </CollapsibleTrigger>
      <CollapsibleContent>
        <ol className="flex flex-col px-2 pb-2">
          {player.timelineParts.map((part, index) => {
            const isCurrent = index === player.currentTimelinePartIndex
            return (
              <li key={part.lineNumber}>
                <button
                  type="button"
                  aria-current={isCurrent ? 'true' : undefined}
                  className={cn(
                    'flex min-h-11 w-full items-center gap-3 rounded-lg px-2 py-2.5 text-left text-sm outline-none hover:bg-accent/50 focus-visible:ring-[3px] focus-visible:ring-ring/50',
                    isCurrent && 'bg-primary/14 font-semibold hover:bg-primary/18',
                  )}
                  onClick={() => {
                    events.handleTimelinePartClick(part.lineNumber)
                  }}
                >
                  <span className={cn('min-w-12 shrink-0 font-semibold whitespace-nowrap tabular-nums', !isCurrent && 'text-primary')}>
                    {clock(part.startSeconds)}
                  </span>
                  <span className="flex-1">
                    {part.title}
                    {isCurrent && <span className="sr-only">{`, ${strings.partCurrent}`}</span>}
                  </span>
                  {isCurrent && <AudioLines aria-hidden className="size-4 shrink-0 text-primary" />}
                </button>
              </li>
            )
          })}
        </ol>
      </CollapsibleContent>
    </Collapsible>
  )
}
