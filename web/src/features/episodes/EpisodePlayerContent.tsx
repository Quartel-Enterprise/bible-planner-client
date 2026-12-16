import { LoaderCircle, MonitorPlay } from 'lucide-react'
import { useEffect, useRef, useState, type RefObject } from 'react'

import { FrameHeader } from '@/components/FrameHeader'
import { ScreenBreadcrumb } from '@/components/ScreenBreadcrumb'
import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import type { EpisodePlayerMessages } from '@/i18n/messages'
import { isInDialog } from '@/lib/isInDialog'
import { useMediaQuery } from '@/lib/useMediaQuery'
import { useOnce } from '@/lib/useOnce'
import { cn } from '@/lib/utils'
import { useScreenLabel, useScreenParents } from '@/navigation/screenPath'
import { useIsTopScreen } from '@/navigation/screenVisibility'
import { EpisodePlayerSheet } from './EpisodePlayerSheets'
import { EpisodePlayerStage, type FullScreen, type StageActions } from './EpisodePlayerStage'
import { EpisodeSeriesCompletedDialog } from './EpisodeSeriesCompleted'
import { EpisodeWatchDetails } from './EpisodeWatchDetails'
import { EpisodeWatchSeriesSection, EpisodeWatchSideCard } from './EpisodeWatchSeries'
import { exitFullScreen } from './fullScreen'
import { minimizeIntoMiniPlayer } from './miniVideo'
import type { EpisodePlayer, EpisodePlayerEvents, EpisodePlayerState, EpisodePlayerStopped } from './model'
import { canSkip, isSheetKey, PHONE_WIDTH_QUERY } from './playerFormat'

/** From this width the series and the transcript stand in a card beside the stage, as on the desktop board. */
const WIDE_PLAYER_QUERY = '(min-width: 1024px)'

/** Where Space keeps its own meaning (pressing a button, typing), so it doesn't play or pause. */
const SPACE_OWNERS = 'input, textarea, select, button, a[href], [role="button"], [role="option"], [role="switch"], [role="radio"], [role="tab"], [contenteditable="true"]'

/** Where the arrow keys keep their own meaning (the position slider, a list's focus, a segmented switch). */
const ARROW_OWNERS = 'input, textarea, select, [role="option"], [role="radio"], [role="slider"], [role="tab"], [contenteditable="true"]'

/**
 * Where a letter is typed rather than a command. Why: the position slider, a range input, keeps the focus after a drag
 * and takes no letters, so F, C, T and I still work from it.
 */
const TYPING_OWNERS = 'input:not([type="range"]), textarea, select, [contenteditable="true"]'

/** What the letter keys do on the watch page, as its menu shows them. */
interface LetterCommands {
  readonly onFullScreen: () => void
  readonly onSubtitles: () => void
  readonly onTranscript: () => void
  readonly onMinimize: () => void
}

/*
 * Why: Space plays or pauses and the arrows skip 10 seconds anywhere on the page but where a control already uses those
 * keys; F, C, T and I do what the stage's menu lists them for. An open dialog keeps its own keys (Escape closes a
 * sheet), and so does a screen pushed over the player. The arrows wait for a position, as the skip buttons do, so
 * loading or a failure never seeks.
 */
function usePlayerShortcuts(
  isActive: boolean,
  isSkippable: boolean,
  events: EpisodePlayerEvents,
  letters: LetterCommands,
) {
  const eventsRef = useRef(events)
  const lettersRef = useRef(letters)
  useEffect(() => {
    eventsRef.current = events
    lettersRef.current = letters
  })
  useEffect(() => {
    if (!isActive) return
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.defaultPrevented || event.altKey || event.ctrlKey || event.metaKey || isInDialog(event.target)) return
      const target = event.target instanceof Element ? event.target : null
      const commands = lettersRef.current
      const letter = event.key.length === 1 ? event.key.toLowerCase() : null
      const isTyping = target?.closest(TYPING_OWNERS) != null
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
      } else if (letter !== null && !isTyping && !event.repeat) {
        const command = { f: commands.onFullScreen, c: commands.onSubtitles, t: commands.onTranscript, i: commands.onMinimize }[letter]
        if (command === undefined) return
        event.preventDefault()
        command()
      }
    }
    window.addEventListener('keydown', onKeyDown)
    return () => {
      window.removeEventListener('keydown', onKeyDown)
    }
  }, [isActive, isSkippable])
}

/** The browser's full screen for the stage, where the browser allows it; it leaves it when a screen covers the player. */
function useFullScreen(): FullScreen & { ref: RefObject<HTMLDivElement | null> } {
  const ref = useRef<HTMLDivElement>(null)
  const [isFullScreen, setIsFullScreen] = useState(false)
  useEffect(() => {
    const onChange = () => {
      setIsFullScreen(ref.current !== null && document.fullscreenElement === ref.current)
    }
    document.addEventListener('fullscreenchange', onChange)
    return () => {
      document.removeEventListener('fullscreenchange', onChange)
    }
  }, [])
  // Why: the screens and dialogs the player opens draw under a full screen element, so it leaves it first.
  const isTop = useIsTopScreen()
  useEffect(() => {
    if (!isTop) exitFullScreen()
  }, [isTop])
  const isSupported = typeof document.fullscreenEnabled === 'boolean' && document.fullscreenEnabled
  const toggle = () => {
    const request = document.fullscreenElement ? document.exitFullscreen() : ref.current?.requestFullscreen()
    request?.catch(() => undefined)
  }
  return { ref, isFullScreen, isSupported, toggle }
}

/*
 * Why: the watch page (board F9WebWatch). From 1024 px the stage and the details stand on the left and the card with
 * the series and the transcript on the right; narrower, one column: on a phone the stage runs edge to edge and stays at
 * the top while the details and the series scroll under it, and a tablet keeps the text to 680 px.
 */
function LoadedPlayer({
  player,
  events,
  actions,
  fullScreenRef,
}: {
  player: EpisodePlayer
  events: EpisodePlayerEvents
  actions: StageActions
  fullScreenRef: RefObject<HTMLDivElement | null>
}) {
  const isWide = useMediaQuery(WIDE_PLAYER_QUERY)
  const isPhone = useMediaQuery(PHONE_WIDTH_QUERY)
  const stage = (
    <EpisodePlayerStage
      player={player}
      events={events}
      actions={actions}
      fullScreenRef={fullScreenRef}
      className={cn(isPhone && !actions.fullScreen.isFullScreen && 'sticky top-(--header-height,3.5rem) z-[5] -mx-4 -mt-4')}
    />
  )
  const details = <EpisodeWatchDetails player={player} events={events} isCompact={isPhone} />
  // Why: one tree at every width, so the stage, the full screen's element, isn't remounted (which leaves the full screen)
  // when going full screen widens the window past 1024 px.
  return (
    <div className={cn(isWide ? 'grid grid-cols-[minmax(0,1fr)_24rem] items-start gap-6' : 'flex flex-col')}>
      <div className="flex min-w-0 flex-col gap-5">
        {stage}
        <div className={cn('flex w-full flex-col gap-5', !isWide && 'mx-auto max-w-[680px]')}>
          {details}
          {!isWide && <EpisodeWatchSeriesSection player={player} events={events} />}
        </div>
      </div>
      {isWide && <EpisodeWatchSideCard player={player} events={events} />}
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
 * The episode's watch page, inside the app's frame under its breadcrumb: the stage with its controls, the episode's
 * details and actions, the series and the transcript, and the gear's sheets. Minimizing it, or going back, leaves the
 * episode playing in the mini player.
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
  const { ref: fullScreenRef, ...fullScreen } = useFullScreen()
  const pageRef = useRef<HTMLDivElement>(null)
  const minimize = () => {
    once(() => {
      const page = pageRef.current
      minimizeIntoMiniPlayer(page?.querySelector<HTMLElement>('[data-stage-surface]') ?? null, page, () => {
        events.handleCloseClick()
      })
    })
  }
  const actions: StageActions = { fullScreen, onMinimize: minimize }
  usePlayerShortcuts(isTop && player != null && !isSheetKey(openSheet), player != null && canSkip(player.status), events, {
    onFullScreen: () => {
      if (fullScreen.isSupported) fullScreen.toggle()
    },
    onSubtitles: () => {
      if (player) events.handleSubtitlesToggle(!player.isSubtitlesEnabled)
    },
    onTranscript: () => {
      exitFullScreen()
      if (player?.isTranscriptOpen) events.handleTranscriptClose()
      else events.handleTranscriptOpen()
    },
    onMinimize: () => {
      exitFullScreen()
      minimize()
    },
  })
  // Why: the dialog can't show over a sheet or a screen covering the player, nor inside the stage's full screen.
  const celebrationCount = isTop && !isSheetKey(openSheet) ? player?.pendingCelebrationEpisodeCount : null
  useEffect(() => {
    if (celebrationCount != null) exitFullScreen()
  }, [celebrationCount])
  const bookName = player?.bookName ?? state?.stopped?.bookName
  const stoppedEpisode = state?.stopped ? strings.episodePlayer.episode(state.stopped.episodeNumber) : null
  const current = player?.title ?? state?.stopped?.title ?? stoppedEpisode ?? title
  // Why: opened from the book's series or its page, the book already names a way back, so it isn't a group again.
  const parents = useScreenParents()
  const groups = bookName && !parents.some((parent) => parent.label === bookName) ? [bookName] : []
  return (
    <div ref={pageRef} className="flex min-h-full flex-col">
      <FrameHeader>
        <ScreenBreadcrumb groups={groups} current={current} />
      </FrameHeader>
      <main className="mx-auto w-full max-w-7xl flex-1 p-4 md:p-6">
        {/* Why: the loaded page's heading is the episode's title under the stage; before it loads, the page keeps one. */}
        {!player && title !== '' && <h1 className="sr-only">{title}</h1>}
        {player ? (
          <LoadedPlayer player={player} events={events} actions={actions} fullScreenRef={fullScreenRef} />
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
