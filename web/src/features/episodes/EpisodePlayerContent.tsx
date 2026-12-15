import { ChevronLeft, LoaderCircle, MonitorPlay } from 'lucide-react'
import { useEffect, useRef } from 'react'

import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import type { EpisodePlayerMessages } from '@/i18n/messages'
import { isInDialog } from '@/lib/isInDialog'
import { useMediaQuery } from '@/lib/useMediaQuery'
import { useOnce } from '@/lib/useOnce'
import { useScreenLabel } from '@/navigation/screenPath'
import { useIsTopScreen } from '@/navigation/screenVisibility'
import {
  EpisodeHeading,
  EpisodeModeToggle,
  EpisodeNextCard,
  EpisodePlaybackButtons,
  EpisodeProgressSlider,
  EpisodeSecondaryActions,
} from './EpisodePlayerControls'
import { EpisodePlayerSheet } from './EpisodePlayerSheets'
import { EpisodePlayerStage, EpisodeStatusCard } from './EpisodePlayerStage'
import { EpisodePlayerTranscript } from './EpisodePlayerTranscript'
import { EpisodeSeriesCompletedDialog } from './EpisodeSeriesCompleted'
import { exitFullScreen } from './fullScreen'
import type { EpisodePlayer, EpisodePlayerEvents, EpisodePlayerState, EpisodePlayerStopped } from './model'
import { canSkip, isSheetKey, isShowingStatusOverlay } from './playerFormat'

/** The window from which the transcript stands beside the player in both modes. */
const WIDE_PLAYER_QUERY = '(min-width: 1024px)'

/** Where Space keeps its own meaning (pressing a button, typing), so it doesn't play or pause. */
const SPACE_OWNERS = 'input, textarea, select, button, a[href], [role="button"], [role="option"], [role="switch"], [role="radio"], [contenteditable="true"]'

/** Where the arrow keys keep their own meaning (the position slider, a list's focus, a segmented switch). */
const ARROW_OWNERS = 'input, textarea, select, [role="option"], [role="radio"], [role="slider"], [role="tab"], [contenteditable="true"]'

/*
 * Why: Space plays or pauses and the arrows skip 15 seconds anywhere on the page but where a control already uses those
 * keys. An open dialog keeps its own keys (Escape closes a sheet), and so does a screen pushed over the player. The
 * arrows wait for a position, as the skip buttons do, so loading or a failure never seeks.
 */
function usePlayerShortcuts(isActive: boolean, isSkippable: boolean, events: EpisodePlayerEvents) {
  const eventsRef = useRef(events)
  useEffect(() => {
    eventsRef.current = events
  })
  useEffect(() => {
    if (!isActive) return
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.defaultPrevented || event.altKey || event.ctrlKey || event.metaKey || isInDialog(event.target)) return
      const target = event.target instanceof Element ? event.target : null
      if (event.key === ' ' && !target?.closest(SPACE_OWNERS)) {
        event.preventDefault()
        // Why: a held Space repeats its keydown, which would play and pause over and over.
        if (!event.repeat) eventsRef.current.handlePlayPauseClick()
      } else if (event.key === 'ArrowLeft' && isSkippable && !target?.closest(ARROW_OWNERS)) {
        event.preventDefault()
        eventsRef.current.handleSkipBackwardClick()
      } else if (event.key === 'ArrowRight' && isSkippable && !target?.closest(ARROW_OWNERS)) {
        event.preventDefault()
        eventsRef.current.handleSkipForwardClick()
      }
    }
    window.addEventListener('keydown', onKeyDown)
    return () => {
      window.removeEventListener('keydown', onKeyDown)
    }
  }, [isActive, isSkippable])
}

function Controls({ player, events }: { player: EpisodePlayer; events: EpisodePlayerEvents }) {
  return (
    <>
      <EpisodeProgressSlider player={player} events={events} />
      <EpisodePlaybackButtons status={player.status} events={events} />
      <EpisodeSecondaryActions player={player} events={events} />
      {player.nextEpisode && <EpisodeNextCard next={player.nextEpisode} bookName={player.bookName} events={events} />}
    </>
  )
}

function StatusPanel({ player, events }: { player: EpisodePlayer; events: EpisodePlayerEvents }) {
  return (
    <EpisodeStatusCard player={player} events={events} className="min-h-56 rounded-2xl bg-episode-stage" />
  )
}

/*
 * Why: a narrow window lays the player out in one column: the video with its controls under it, or the podcast's
 * transcript (or the card of its status) between the heading and the controls. A wide one keeps the transcript beside
 * the player in both modes.
 */
function LoadedPlayer({ player, events }: { player: EpisodePlayer; events: EpisodePlayerEvents }) {
  const isWide = useMediaQuery(WIDE_PLAYER_QUERY)
  const isVideo = !player.isAudioOnly
  const isCovered = isShowingStatusOverlay(player)
  const transcript = (
    <EpisodePlayerTranscript
      lines={player.transcript}
      currentLineNumber={player.currentLineNumber}
      events={events}
      className={isWide ? 'h-[calc(100svh-7rem)]' : 'h-[50svh] min-h-72'}
    />
  )
  const main = (
    <div className="flex min-w-0 flex-col gap-5">
      {isVideo && <EpisodePlayerStage player={player} events={events} />}
      <div className="mx-auto flex w-full max-w-2xl flex-col gap-5">
        <EpisodeModeToggle isAudioOnly={player.isAudioOnly} events={events} />
        <EpisodeHeading player={player} />
        {!isVideo && isCovered && <StatusPanel player={player} events={events} />}
        {!isVideo && !isCovered && !isWide && transcript}
        <Controls player={player} events={events} />
      </div>
    </div>
  )
  if (!isWide) return main
  return (
    <div className="grid grid-cols-[minmax(0,1fr)_24rem] items-start gap-6">
      {main}
      {transcript}
    </div>
  )
}

/** The episode no longer plays (stopped elsewhere, an account change, a paywall left), so it offers to play again. */
function StoppedPlayer({ stopped, events }: { stopped: EpisodePlayerStopped; events: EpisodePlayerEvents }) {
  const { episodePlayer: strings } = useMessages()
  return (
    <div className="flex flex-col items-center gap-3 px-6 pt-16 text-center">
      <MonitorPlay aria-hidden className="size-10 text-muted-foreground" strokeWidth={1.6} />
      <h2 className="text-lg font-semibold">{stopped.title ?? strings.episode(stopped.episodeNumber)}</h2>
      <p className="text-sm text-muted-foreground">{strings.stopped}</p>
      <Button
        className="rounded-full"
        onClick={() => {
          events.handleRetryClick()
        }}
      >
        {strings.play}
      </Button>
    </div>
  )
}

function LoadingPlayer() {
  const { episodePlayer: strings } = useMessages()
  return (
    <div role="status" className="flex flex-col items-center gap-3 pt-16 text-muted-foreground">
      <LoaderCircle aria-hidden className="size-8 animate-spin" />
      <p className="text-sm">{strings.loading}</p>
    </div>
  )
}

function titleOf(state: EpisodePlayerState | null, strings: EpisodePlayerMessages): string {
  if (state?.player) return strings.title(state.player.bookName, state.player.episodeNumber)
  if (state?.stopped) return strings.title(state.stopped.bookName, state.stopped.episodeNumber)
  return ''
}

interface Props {
  /** null until the presenter's first state. */
  state: EpisodePlayerState | null
  events: EpisodePlayerEvents
}

/**
 * The episode player: the 16:9 stage or the podcast's transcript, the controls, the next episode and the settings
 * sheets. It fills the page, under a bar with the way out; leaving it keeps the episode playing.
 */
export function EpisodePlayerContent({ state, events }: Props) {
  const strings = useMessages()
  const isTop = useIsTopScreen()
  // Why: whether the player is on top, from its loading state on, so the root's mini player steps aside at once.
  useEffect(() => {
    events.handleShownChange(isTop)
  }, [events, isTop])
  // Why: a hidden tab plays the audio on, so the stage stops following it there and catches up when shown again.
  useEffect(() => {
    const update = () => {
      events.handleVisibleChange(!document.hidden)
    }
    update()
    document.addEventListener('visibilitychange', update)
    return () => {
      document.removeEventListener('visibilitychange', update)
    }
  }, [events])
  // Why: closing pops the route once it lands, so a second click meanwhile would pop the screen below too.
  const once = useOnce()
  const close = () => {
    once(() => {
      events.handleCloseClick()
    })
  }
  const title = titleOf(state, strings.episodePlayer)
  // Why: the reader a reference opens names the player as where it came from, and going back from it closes it.
  useScreenLabel(title || null, close)
  const player = state?.status === 'loaded' ? state.player : null
  const openSheet = player?.openSheet
  usePlayerShortcuts(isTop && player != null && !isSheetKey(openSheet), player != null && canSkip(player.status), events)
  // Why: the dialog can't show over a sheet or a screen covering the player, nor inside the stage's full screen.
  const celebrationCount = isTop && !isSheetKey(openSheet) ? player?.pendingCelebrationEpisodeCount : null
  useEffect(() => {
    if (celebrationCount != null) exitFullScreen()
  }, [celebrationCount])
  return (
    <div className="flex min-h-svh flex-col">
      <header className="sticky top-0 z-10 flex h-14 items-center gap-2 border-b bg-background/90 px-2 backdrop-blur md:px-4">
        <Button variant="ghost" size="icon" aria-label={strings.episodePlayer.close} onClick={close}>
          <ChevronLeft aria-hidden />
        </Button>
        <h1 className="min-w-0 flex-1 truncate text-base font-semibold">{title}</h1>
      </header>
      <main className="mx-auto w-full max-w-7xl flex-1 p-4 md:p-6">
        {player ? (
          <LoadedPlayer player={player} events={events} />
        ) : state?.status === 'stopped' && state.stopped ? (
          <StoppedPlayer stopped={state.stopped} events={events} />
        ) : (
          <LoadingPlayer />
        )}
      </main>
      {player && isSheetKey(openSheet) && <EpisodePlayerSheet sheet={openSheet} player={player} events={events} />}
      {/* Why: the next episode's countdown waits until the person closes the celebration. */}
      {player && (
        <EpisodeSeriesCompletedDialog
          bookName={player.bookName}
          episodeCount={celebrationCount}
          onDismiss={(episodeCount) => {
            events.handleSeriesCompletedShown(episodeCount)
          }}
        />
      )}
    </div>
  )
}
