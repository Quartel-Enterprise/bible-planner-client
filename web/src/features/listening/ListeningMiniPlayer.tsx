import { LoaderCircle, Lock, Pause, Play, SkipForward, X } from 'lucide-react'
import type { ReactNode } from 'react'

import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import type { BookNames } from '@/lib/format'
import { cn } from '@/lib/utils'
import { chapterTitle } from '@/features/read/format'
import { playbackSubtitle, unavailableActionText, unavailableKey, verseReference } from './format'
import type { ListeningPlayer, MiniPlayerEventKey } from './model'

interface Props {
  player: ListeningPlayer
  bookNames: BookNames
  onEvent: (key: MiniPlayerEventKey) => void
  className?: string
}

function SideButton({ label, onClick, children }: { label: string; onClick: () => void; children: ReactNode }) {
  return (
    <Button variant="ghost" size="icon" aria-label={label} className="size-9 shrink-0 rounded-full" onClick={onClick}>
      {children}
    </Button>
  )
}

/*
 * Why: the web's mini player, as the v2 design draws the episodes' one: a bar across the bottom with the progress as a
 * thin line on its top, the chapter and where it stands, a tap there opening the player, and the controls beside it.
 * While the chapter can't play it says why with its way out (sign in, try again); a locked next chapter offers its
 * unlock; an interrupted one, to resume. Only the play button is filled, as the design's.
 */
export function ListeningMiniPlayer({ player, bookNames, onEvent, className }: Props) {
  const { listening: strings, read } = useMessages()
  const unavailable = unavailableKey(player.status)
  const send = (key: MiniPlayerEventKey) => () => {
    onEvent(key)
  }
  let title: string
  let subtitle: string
  let actions: ReactNode
  if (unavailable) {
    const copy = strings.unavailable[unavailable]
    const actionText = unavailableActionText(unavailable, strings)
    title = copy.title(player.versionAbbreviation)
    subtitle = copy.body
    actions = actionText && (
      <Button variant="outline" size="sm" onClick={send('unavailable_action')}>
        {actionText}
      </Button>
    )
  } else if (player.status === 'next_locked') {
    title = strings.lockedTitle(chapterTitle(player.lockedChapter ?? player.chapter, bookNames, read))
    subtitle = strings.lockedBody
    actions = (
      <Button variant="outline" size="sm" onClick={send('unlock_next')}>
        <Lock aria-hidden />
        {strings.unlock}
      </Button>
    )
  } else if (player.status === 'interrupted') {
    title = strings.interruptedTitle
    subtitle = strings.pausedAt(verseReference(player, bookNames, strings, read))
    actions = (
      <Button variant="outline" size="sm" onClick={send('play_pause')}>
        {strings.resume}
      </Button>
    )
  } else {
    const isPreparing = player.status === 'preparing'
    const isPlaying = player.status === 'playing'
    title = isPreparing ? strings.preparing : verseReference(player, bookNames, strings, read)
    subtitle = isPreparing
      ? `${chapterTitle(player.chapter, bookNames, read)} · ${player.versionAbbreviation}`
      : playbackSubtitle(player, strings)
    actions = (
      <>
        <Button
          size="icon"
          aria-label={isPlaying || isPreparing ? strings.pause : strings.play}
          className="size-10 shrink-0 rounded-full"
          onClick={send('play_pause')}
        >
          {isPreparing ? (
            <LoaderCircle aria-hidden className="animate-spin" />
          ) : isPlaying ? (
            <Pause aria-hidden className="fill-current" />
          ) : (
            <Play aria-hidden className="fill-current" />
          )}
        </Button>
        <SideButton label={strings.nextVerse} onClick={send('next_verse')}>
          <SkipForward aria-hidden />
        </SideButton>
      </>
    )
  }
  return (
    <div
      role="region"
      aria-label={strings.nowPlaying}
      className={cn(
        'relative flex h-16 items-center gap-3 overflow-hidden border-t bg-background pr-3 pl-4 font-sans',
        className,
      )}
    >
      <span
        role="progressbar"
        aria-label={strings.position}
        aria-valuemin={0}
        aria-valuemax={100}
        aria-valuenow={Math.round(player.progress * 100)}
        className="absolute inset-x-0 top-0 h-0.5 bg-muted"
      >
        <span className="block h-full bg-primary" style={{ width: `${String(player.progress * 100)}%` }} />
      </span>
      <button
        type="button"
        aria-label={`${strings.openPlayer}, ${title}`}
        className="flex min-w-0 flex-1 flex-col rounded-md text-left outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50"
        onClick={send('open')}
      >
        <span className="truncate text-sm leading-[18px] font-semibold">{title}</span>
        <span className="truncate text-xs leading-4 text-muted-foreground">{subtitle}</span>
      </button>
      <span className="flex shrink-0 items-center gap-1">{actions}</span>
      <Button
        variant="ghost"
        size="icon"
        aria-label={strings.close}
        className="size-8 shrink-0 rounded-full text-muted-foreground"
        onClick={send('close')}
      >
        <X aria-hidden />
      </Button>
    </div>
  )
}
