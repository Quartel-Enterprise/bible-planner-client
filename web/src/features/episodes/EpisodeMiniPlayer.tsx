import { FastForward, LoaderCircle, Pause, Play, RotateCcw, RotateCw } from 'lucide-react'

import { MiniPlayerBar, MiniPlayerSideButton } from '@/components/MiniPlayerBar'
import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import type { EpisodeMiniPlayerMessages } from '@/i18n/messages'
import type { EpisodeMiniPlayer as EpisodeMiniPlayerModel, EpisodeMiniPlayerEventKey } from './model'

interface Props {
  player: EpisodeMiniPlayerModel
  onEvent: (key: EpisodeMiniPlayerEventKey) => void
  className?: string
}

function subtitleOf(player: EpisodeMiniPlayerModel, strings: EpisodeMiniPlayerMessages): string {
  switch (player.status) {
    case 'loading':
      return strings.loading
    case 'failed':
      return strings.failed
    case 'ended':
      return strings.finished
    default:
      return strings.subtitle(player.seriesTitle, player.remainingText)
  }
}

function PlayIcon({ status }: { status: string }) {
  switch (status) {
    case 'playing':
      return <Pause aria-hidden className="fill-current" />
    case 'failed':
      return <RotateCw aria-hidden />
    case 'ended':
      return <RotateCcw aria-hidden />
    default:
      return <Play aria-hidden className="fill-current" />
  }
}

function playLabelOf(status: string, strings: EpisodeMiniPlayerMessages): string {
  switch (status) {
    case 'playing':
      return strings.pause
    case 'failed':
      return strings.retry
    case 'ended':
      return strings.listenAgain
    default:
      return strings.play
  }
}

/*
 * Why: the episode's mini player, the chapter's bar with the episode's first scene before its title: the episode and
 * its series with the time left, a tap there opening the player, play or pause, 15 seconds forward and a way to stop.
 * A failed episode's play button tries again and an ended one's plays it over; a loading one shows a spinner, no button.
 */
export function EpisodeMiniPlayer({ player, onEvent, className }: Props) {
  const { episodeMiniPlayer: strings } = useMessages()
  const send = (key: EpisodeMiniPlayerEventKey) => () => {
    onEvent(key)
  }
  const isPlayback = player.status === 'playing' || player.status === 'paused'
  return (
    <MiniPlayerBar
      label={strings.nowPlaying}
      progressLabel={strings.position}
      progress={player.progress}
      title={player.title}
      subtitle={subtitleOf(player, strings)}
      // Why: the web draws no episode player yet, so the ViewModel plays or pauses on this tap instead of opening one.
      openLabel={playLabelOf(player.status, strings)}
      onOpen={send('open')}
      closeLabel={strings.stop}
      onClose={send('close')}
      className={className}
      leading={
        <span aria-hidden className="size-10 shrink-0 overflow-hidden rounded-lg bg-primary/15">
          {player.artworkUrl && <img src={player.artworkUrl} alt="" className="size-full object-cover" />}
        </span>
      }
      actions={
        <>
          {player.status === 'loading' ? (
            <span aria-hidden className="flex size-10 shrink-0 items-center justify-center">
              <LoaderCircle className="size-5 animate-spin text-muted-foreground" />
            </span>
          ) : (
            <Button
              size="icon"
              aria-label={playLabelOf(player.status, strings)}
              className="size-10 shrink-0 rounded-full"
              onClick={send('play_pause')}
            >
              <PlayIcon status={player.status} />
            </Button>
          )}
          {isPlayback && (
            <MiniPlayerSideButton label={strings.skipForward} onClick={send('skip_forward')}>
              <FastForward aria-hidden />
            </MiniPlayerSideButton>
          )}
        </>
      }
    />
  )
}
