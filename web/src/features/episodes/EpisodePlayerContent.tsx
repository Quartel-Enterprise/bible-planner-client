import { LoaderCircle, MonitorPlay } from 'lucide-react'
import { useEffect, useMemo, useRef, useState, type RefObject } from 'react'
import { createPortal } from 'react-dom'

import { FrameHeader } from '@/components/FrameHeader'
import { ScreenBreadcrumb } from '@/components/ScreenBreadcrumb'
import { WhileSeen } from '@/components/WhileSeen'
import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import type { EpisodePlayerMessages } from '@/i18n/messages'
import { useIsTabHidden } from '@/lib/useIsTabHidden'
import { useMediaQuery } from '@/lib/useMediaQuery'
import { useOnce } from '@/lib/useOnce'
import { useSkipRun } from '@/lib/useSkipRun'
import { cn } from '@/lib/utils'
import { useScreenLabel, useScreenParents } from '@/navigation/screenPath'
import { useIsTopScreen } from '@/navigation/screenVisibility'
import { EpisodePictureInPictureStage } from './EpisodePictureInPictureStage'
import { EpisodePlayerDrawer } from './EpisodePlayerSheets'
import { EpisodePlayerStage } from './EpisodePlayerStage'
import { EpisodeSeriesCompletedDialog } from './EpisodeSeriesCompleted'
import { EpisodeShortcutsDialog } from './EpisodeShortcutsDialog'
import { canSetVolume } from './episodeVolume'
import { EpisodeWatchDetails } from './EpisodeWatchDetails'
import { EpisodeWatchSeriesSection, EpisodeWatchSideCard } from './EpisodeWatchSeries'
import { exitFullScreen } from './fullScreen'
import { minimizeIntoMiniPlayer } from './miniVideo'
import type { EpisodePlayer, EpisodePlayerEvents, EpisodePlayerState, EpisodePlayerStopped } from './model'
import { isSheetKey, PHONE_LANDSCAPE_QUERY, PHONE_WIDTH_QUERY } from './playerFormat'
import { supportedShortcuts } from './playerShortcuts'
import { PlayerShortcutsContext } from './playerShortcutsContext'
import type { FullScreen, StageActions } from './stageActions'
import { useEpisodePictureInPicture } from './useEpisodePictureInPicture'
import { useEscapeForPanel } from './useEscapeForPanel'
import { usePlayerShortcuts } from './usePlayerShortcuts'

/** From this width the series and the transcript stand in a card beside the stage, as on the desktop board. */
const WIDE_PLAYER_QUERY = '(min-width: 1024px)'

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
 * the series and the transcript on the right; the theater mode gives the stage the page's whole width and puts both
 * under it. Narrower, one column: on a phone the stage runs edge to edge and stays at the top while the details and the
 * series scroll under it, and a tablet keeps the text to 680 px.
 */
const COLUMNS =
  'grid grid-cols-[minmax(0,1fr)_20rem] grid-rows-[auto_1fr] items-start gap-x-6 gap-y-5 xl:grid-cols-[minmax(0,1fr)_24rem]'

// Why: the outer tracks take what a wide window has left over, so what is under the video stays as wide as without it.
const THEATER_COLUMNS =
  'grid grid-cols-[minmax(0,1fr)_minmax(0,51.5rem)_21.5rem_minmax(0,1fr)] items-start gap-y-5 xl:grid-cols-[minmax(0,1fr)_minmax(0,51.5rem)_25.5rem_minmax(0,1fr)]'

function LoadedPlayer({
  player,
  events,
  actions,
  isWide,
  isPhone,
  isTouch,
  fullScreenRef,
}: {
  player: EpisodePlayer
  events: EpisodePlayerEvents
  actions: StageActions
  isWide: boolean
  /** Below the tablet's width, upright: the stage runs edge to edge. */
  isPhone: boolean
  isTouch: boolean
  fullScreenRef: RefObject<HTMLDivElement | null>
}) {
  const isTheater = actions.theater?.isOn === true
  const stage = (
    <EpisodePlayerStage
      player={player}
      events={events}
      actions={actions}
      isTouch={isTouch}
      fullScreenRef={fullScreenRef}
      className={cn(
        'min-w-0',
        isTheater && 'col-span-full',
        isPhone && !actions.fullScreen.isFullScreen && 'sticky top-(--header-height,3.5rem) z-[5] -mx-4 -mt-4',
      )}
    />
  )
  const details = <EpisodeWatchDetails player={player} events={events} isCompact={isPhone} />
  // Why: one tree at every width and in the theater mode, so the stage, the full screen's element, isn't remounted (which
  // leaves the full screen) when going full screen widens the window past 1024 px.
  return (
    <div className={isTheater ? THEATER_COLUMNS : isWide ? COLUMNS : 'flex flex-col gap-5'}>
      {stage}
      <div
        className={cn(
          'flex w-full min-w-0 flex-col gap-5',
          !isWide && 'mx-auto max-w-[680px]',
          isTheater && 'col-start-2',
        )}
      >
        {details}
        {!isWide && <EpisodeWatchSeriesSection player={player} events={events} />}
      </div>
      {isWide && (
        <EpisodeWatchSideCard
          player={player}
          events={events}
          className={isTheater ? 'col-start-3 ml-6' : 'col-start-2 row-span-2 row-start-1'}
        />
      )}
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
  const player = state?.status === 'loaded' ? state.player : null
  const pictureInPicture = useEpisodePictureInPicture(player ?? null, isTop, events)
  const isTabHidden = useIsTabHidden()
  const isStageSeen = !isTabHidden || pictureInPicture !== null
  // Why: a hidden tab plays the audio on, so the stage stops following it there and catches up when shown again, unless
  // the Picture-in-Picture window draws it meanwhile.
  useEffect(() => {
    events.handleVisibleChange(isStageSeen)
  }, [events, isStageSeen])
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
  const isWide = useMediaQuery(WIDE_PLAYER_QUERY)
  const isPhoneWidth = useMediaQuery(PHONE_WIDTH_QUERY)
  const isPhoneLandscape = useMediaQuery(PHONE_LANDSCAPE_QUERY)
  const isTouch = isPhoneWidth || isPhoneLandscape
  const actions: StageActions = {
    fullScreen,
    theater:
      player && isWide && !isTouch && !fullScreen.isFullScreen
        ? {
            isOn: player.isTheaterModeEnabled,
            toggle: () => {
              events.handleTheaterModeToggle(!player.isTheaterModeEnabled)
            },
          }
        : null,
    onMinimize: minimize,
    clickSkips: useSkipRun(),
    keySkips: useSkipRun(),
  }
  const isSheetOpen = isSheetKey(openSheet)
  const [hasVolume] = useState(canSetVolume)
  const playerShortcuts = player?.shortcuts
  const hasTheater = actions.theater !== null
  // Why: the page renders ten times a second, while the shortcuts only change with the layout.
  const shortcuts = useMemo(
    () =>
      playerShortcuts
        ? supportedShortcuts(playerShortcuts, { hasFullScreen: fullScreen.isSupported, hasTheater, hasVolume })
        : [],
    [playerShortcuts, fullScreen.isSupported, hasTheater, hasVolume],
  )
  usePlayerShortcuts({
    player: isTop && !isSheetOpen ? (player ?? null) : null,
    shortcuts,
    events,
    actions,
    onSkip: actions.keySkips.show,
  })
  useEscapeForPanel(fullScreen.isFullScreen && isSheetOpen)
  // Why: the dialog can't show over a sheet or a screen covering the player, nor inside the stage's full screen.
  const celebrationCount = isTop && !isSheetOpen ? player?.pendingCelebrationEpisodeCount : null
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
      <main className={cn('mx-auto w-full flex-1 p-4 md:p-6', actions.theater?.isOn !== true && 'max-w-7xl')}>
        {/* Why: the loaded page's heading is the episode's title under the stage; before it loads, the page keeps one. */}
        {!player && title !== '' && <h1 className="sr-only">{title}</h1>}
        {player ? (
          <PlayerShortcutsContext value={shortcuts}>
            {/* Why: the Picture-in-Picture window follows the episode at every tick, which the hidden page needn't. */}
            <WhileSeen isSeen={!isTabHidden}>
              <LoadedPlayer
                player={player}
                events={events}
                actions={actions}
                isWide={isWide}
                isPhone={isPhoneWidth}
                isTouch={isTouch}
                fullScreenRef={fullScreenRef}
              />
            </WhileSeen>
          </PlayerShortcutsContext>
        ) : state?.status === 'stopped' && state.stopped ? (
          <StoppedPlayer stopped={state.stopped} events={events} />
        ) : (
          <LoadingPlayer />
        )}
      </main>
      {player && isTouch && isSheetKey(openSheet) && openSheet !== 'shortcuts' && (
        <EpisodePlayerDrawer sheet={openSheet} player={player} events={events} />
      )}
      {player && openSheet === 'shortcuts' && (
        <EpisodeShortcutsDialog
          shortcuts={shortcuts}
          edit={player.shortcutEdit ?? null}
          isAnyChanged={player.isAnyShortcutChanged}
          isFullScreen={fullScreen.isFullScreen}
          events={events}
        />
      )}
      {player &&
        pictureInPicture &&
        createPortal(
          <EpisodePictureInPictureStage
            player={player}
            shortcuts={shortcuts}
            events={events}
            keySource={pictureInPicture}
          />,
          pictureInPicture.document.body,
        )}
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
