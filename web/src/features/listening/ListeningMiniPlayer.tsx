import { LoaderCircle, Lock, Pause, Play, SkipForward } from 'lucide-react'
import type { ReactNode } from 'react'

import { MiniPlayerBar, MiniPlayerSideButton } from '@/components/MiniPlayerBar'
import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import type { BookNames } from '@/lib/format'
import { chapterTitle } from '@/features/read/format'
import { playbackSubtitle, unavailableActionText, unavailableKey, verseReference } from './format'
import type { ListeningPlayer, MiniPlayerEventKey } from './model'

interface Props {
  player: ListeningPlayer
  bookNames: BookNames
  onEvent: (key: MiniPlayerEventKey) => void
  className?: string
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
        <MiniPlayerSideButton label={strings.nextVerse} onClick={send('next_verse')}>
          <SkipForward aria-hidden />
        </MiniPlayerSideButton>
      </>
    )
  }
  return (
    <MiniPlayerBar
      label={strings.nowPlaying}
      progressLabel={strings.position}
      progress={player.progress}
      title={title}
      subtitle={subtitle}
      openLabel={strings.openPlayer}
      onOpen={send('open')}
      closeLabel={strings.close}
      onClose={send('close')}
      actions={actions}
      className={className}
    />
  )
}
