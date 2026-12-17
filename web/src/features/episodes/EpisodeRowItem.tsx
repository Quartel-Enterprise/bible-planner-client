import { AudioLines, CircleCheck, CircleDashed, LoaderCircle, Lock, MoreVertical, Play } from 'lucide-react'

import { Button } from '@/components/ui/button'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { useMessages } from '@/i18n/I18nProvider'
import { cn, itemHoverTint, stretchedButton } from '@/lib/utils'
import { EpisodeTile } from './EpisodeArt'
import { rowMeta, rowStateText } from './format'
import type { EpisodeRow } from './model'

/*
 * Why: a tap on the playing row opens the player rather than pausing it, so it shows that it plays (as the SwiftUI row
 * does), not a pause; loading shows a spinner, a Pro episode its lock, and any other a play button.
 */
function TrailingIcon({ row }: { row: EpisodeRow }) {
  if (row.playback === 'loading') return <LoaderCircle aria-hidden className="size-5 animate-spin text-primary" />
  if (row.playback === 'playing') return <AudioLines aria-hidden className="size-5 text-primary" />
  if (row.isLocked) return <Lock aria-hidden className="size-5 text-muted-foreground" />
  return <Play aria-hidden className="size-5 fill-current text-primary" />
}

/** The row's menu: marks the episode as listened, or as not listened once it is. */
function EpisodeRowMenu({ row, onListenedToggle }: { row: EpisodeRow; onListenedToggle: (isListened: boolean) => void }) {
  const { episodes: strings } = useMessages()
  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <Button
          variant="ghost"
          size="icon"
          aria-label={`${strings.moreOptions}, ${strings.episodeNumber(row.number)}`}
          className="relative shrink-0 text-muted-foreground"
        >
          <MoreVertical aria-hidden />
        </Button>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end">
        <DropdownMenuItem
          onSelect={() => {
            onListenedToggle(!row.isFinished)
          }}
        >
          {row.isFinished ? <CircleDashed aria-hidden /> : <CircleCheck aria-hidden />}
          {row.isFinished ? strings.markNotListened : strings.markListened}
        </DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenu>
  )
}

interface Props {
  row: EpisodeRow
  /** The line above the title: the episode's number, or its book and number where several series mix ("Genesis · Ep. 3"). */
  label: string
  onClick: () => void
  /** The menu that marks it as listened or not; left out where the row has no menu (a search's results). */
  onListenedToggle?: (isListened: boolean) => void
}

/** An episode: its tile, number, title, chapters and length; the row plays it, opens its player, or the paywall. */
export function EpisodeRowItem({ row, label, onClick, onListenedToggle }: Props) {
  const { episodes: strings } = useMessages()
  const state = rowStateText(row, strings)
  const isActive = row.playback !== 'none'
  return (
    <li
      className={cn(
        'relative flex items-center gap-3.5 overflow-hidden border-x border-b py-2.5 ps-3 first:rounded-t-xl first:border-t last:rounded-b-xl',
        onListenedToggle ? 'pe-1' : 'pe-2',
        isActive ? 'bg-secondary text-secondary-foreground' : cn('bg-card text-card-foreground', itemHoverTint),
      )}
    >
      <EpisodeTile
        episodeNumber={row.number}
        progressPercent={row.progressPercent}
        isFinished={row.isFinished}
        isLocked={row.isLocked}
        imageUrl={row.thumbnailUrl}
        className="w-24 sm:w-28"
      />
      <button
        type="button"
        aria-busy={row.playback === 'loading'}
        className={cn(stretchedButton, 'min-w-0 flex-1')}
        onClick={onClick}
      >
        <span className="block text-xs text-muted-foreground">{label}</span>
        <span className="line-clamp-2 text-sm font-semibold">{row.title}</span>
        <span className="block text-xs text-muted-foreground">{rowMeta(row, strings)}</span>
        {state && <span className="sr-only">, {state}</span>}
      </button>
      <span className="flex size-10 shrink-0 items-center justify-center">
        <TrailingIcon row={row} />
      </span>
      {onListenedToggle && <EpisodeRowMenu row={row} onListenedToggle={onListenedToggle} />}
    </li>
  )
}
