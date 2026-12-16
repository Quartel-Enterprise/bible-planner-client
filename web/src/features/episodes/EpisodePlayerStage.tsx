import {
  AudioLines,
  BookOpen,
  Captions,
  CaptionsOff,
  Check,
  ChevronDown,
  Clock,
  Link,
  LoaderCircle,
  Maximize,
  Minimize,
  ChevronsLeft,
  ChevronsRight,
  Pause,
  Play,
  Settings,
  SkipBack,
  SkipForward,
  TextQuote,
} from 'lucide-react'
import { useCallback, useEffect, useRef, useState, type ReactNode, type RefObject } from 'react'

import { RootSnackbarHost, useRootSnackbar } from '@/components/RootSnackbar'
import { SeekSlider } from '@/components/SeekSlider'
import {
  ContextMenu,
  ContextMenuContent,
  ContextMenuGroup,
  ContextMenuItem,
  ContextMenuLabel,
  ContextMenuSeparator,
  ContextMenuShortcut,
  ContextMenuTrigger,
} from '@/components/ui/context-menu'
import { useMessages } from '@/i18n/I18nProvider'
import { copyText } from '@/lib/links'
import { useMediaQuery } from '@/lib/useMediaQuery'
import { cn } from '@/lib/utils'
import { EpisodeStageElements } from './EpisodeStageElements'
import { SceneImage, StageFit, StageSubtitle } from './EpisodeStagePicture'
import { EpisodeStatusCard } from './EpisodeStageStatus'
import { exitFullScreen } from './fullScreen'
import type { EpisodePlayer, EpisodePlayerEvents } from './model'
import { canSkip, chaptersText, clock, CONTROLS_HIDE_MS, isShowingStatusOverlay, sceneKey } from './playerFormat'

/** The browser's full screen of the stage, where the browser allows it. */
export interface FullScreen {
  readonly isFullScreen: boolean
  readonly isSupported: boolean
  readonly toggle: () => void
}

/** What the stage offers beyond the player's own events: leaving it for the mini player and the full screen. */
export interface StageActions {
  readonly fullScreen: FullScreen
  readonly onMinimize: () => void
}

/** How often a moving pointer starts the countdown over: it moves many times a frame, and each start re-renders. */
const MOVE_RESTART_MS = 250

/*
 * Why: the controls live on the stage (board F9WebWatch): a tap or the pointer shows them, and they hide again 3 s after
 * the last move while the episode plays. Paused, loading or covered by a card, they stay. Focus inside the stage, from the
 * keyboard, keeps them as long as it does.
 */
function useStageControls(isPlaying: boolean, isHeld: boolean) {
  const [isHidden, setIsHidden] = useState(false)
  const [hasFocus, setHasFocus] = useState(false)
  // Why: each move or tap counts, so the countdown that hides the controls starts over from it.
  const [moves, setMoves] = useState(0)
  // Why: playing again, by a key or the menu with no move, shows the controls for their 3 s rather than none.
  const [wasPlaying, setWasPlaying] = useState(isPlaying)
  if (wasPlaying !== isPlaying) {
    setWasPlaying(isPlaying)
    setIsHidden(false)
    setMoves((count) => count + 1)
  }
  useEffect(() => {
    if (!isPlaying || isHidden) return
    const timer = window.setTimeout(() => {
      setIsHidden(true)
    }, CONTROLS_HIDE_MS)
    return () => {
      window.clearTimeout(timer)
    }
  }, [isPlaying, isHidden, moves])
  const show = useCallback(() => {
    setIsHidden(false)
    setMoves((count) => count + 1)
  }, [])
  const hide = useCallback(() => {
    if (isPlaying) setIsHidden(true)
  }, [isPlaying])
  return { isShown: !isHidden || !isPlaying || hasFocus || isHeld, show, hide, setHasFocus }
}

function StageIconButton({
  label,
  onClick,
  isLarge = false,
  children,
}: {
  label: string
  onClick: () => void
  isLarge?: boolean
  children: ReactNode
}) {
  return (
    <button
      type="button"
      aria-label={label}
      className={cn(
        'pointer-events-auto relative flex flex-none items-center justify-center rounded-full text-white outline-none hover:bg-white/10 focus-visible:ring-[3px] focus-visible:ring-white/60',
        isLarge ? 'size-13 [&_svg]:size-7' : 'size-11 [&_svg]:size-5',
      )}
      onClick={(event) => {
        // Why: a clicked button keeps the focus, and Space on it would press it again instead of playing or pausing.
        if (event.detail > 0) event.currentTarget.blur()
        onClick()
      }}
    >
      {children}
    </button>
  )
}

/** How long the "-10" or "+10" of a double click and the "Autoplay is on" of the switch stay over the picture. */
const SKIP_FEEDBACK_MS = 700
const AUTOPLAY_FEEDBACK_MS = 1500

/** The seconds a run of double clicks on one side skipped, shown on that side until they stop. */
interface SkipFeedback {
  readonly side: 'back' | 'forward'
  readonly seconds: number
  readonly id: number
}

/** The previous or next episode in a dark circle, greyed while there is none, as a video app's playlist buttons. */
function EpisodeStepButton({
  label,
  isEnabled,
  onClick,
  children,
}: {
  label: string
  isEnabled: boolean
  onClick: () => void
  children: ReactNode
}) {
  return (
    <button
      type="button"
      aria-label={label}
      disabled={!isEnabled}
      className="flex size-12 items-center justify-center rounded-full bg-episode-stage/45 text-white outline-none enabled:hover:bg-episode-stage/65 focus-visible:ring-[3px] focus-visible:ring-white/60 disabled:opacity-40 [&_svg]:size-6 [&_svg]:fill-current"
      onClick={(event) => {
        if (event.detail > 0) event.currentTarget.blur()
        onClick()
      }}
    >
      {children}
    </button>
  )
}

/** Autoplay as a video app's switch at the top of the stage: a track whose knob plays while it is on. */
function AutoPlaySwitch({ isOn, onToggle }: { isOn: boolean; onToggle: () => void }) {
  const { episodePlayer: strings } = useMessages()
  return (
    <button
      type="button"
      role="switch"
      aria-checked={isOn}
      aria-label={strings.autoplay}
      className="pointer-events-auto relative flex size-11 flex-none items-center justify-center rounded-full outline-none focus-visible:ring-[3px] focus-visible:ring-white/60"
      onClick={(event) => {
        if (event.detail > 0) event.currentTarget.blur()
        onToggle()
      }}
    >
      <span aria-hidden className={cn('h-4 w-10 rounded-full', isOn ? 'bg-white/55' : 'bg-white/30')} />
      <span
        aria-hidden
        className={cn(
          'absolute top-1/2 flex size-6 -translate-y-1/2 items-center justify-center rounded-full transition-[left] duration-200 [&_svg]:size-3.5 [&_svg]:fill-current',
          isOn ? 'left-[18px] bg-white text-black' : 'left-0.5 bg-neutral-600 text-white',
        )}
      >
        {isOn ? <Play /> : <Pause />}
      </span>
    </button>
  )
}

function PlayPauseButton({ status, events }: { status: string; events: EpisodePlayerEvents }) {
  const { episodePlayer: strings } = useMessages()
  const isPlaying = status === 'playing'
  return (
    <button
      type="button"
      aria-label={isPlaying ? strings.pause : strings.play}
      aria-busy={status === 'loading'}
      className="flex size-18 items-center justify-center rounded-full bg-episode-stage/60 text-white outline-none hover:bg-episode-stage/75 focus-visible:ring-[3px] focus-visible:ring-white/60 [&_svg]:size-8"
      onClick={(event) => {
        if (event.detail > 0) event.currentTarget.blur()
        events.handlePlayPauseClick()
      }}
    >
      {status === 'loading' ? (
        <LoaderCircle aria-hidden className="animate-spin" />
      ) : isPlaying ? (
        <Pause aria-hidden className="fill-current" />
      ) : (
        <Play aria-hidden className="fill-current" />
      )}
    </button>
  )
}

/**
 * The position along the stage's bottom edge, always in view, which seeks where it is let go, with the time above it
 * while the controls show: the dragged time while dragging.
 */
function StageProgress({
  player,
  events,
  isTimeShown,
  isLifted,
}: {
  player: EpisodePlayer
  events: EpisodePlayerEvents
  isTimeShown: boolean
  /** Full screen, where the bar sits off the screen's edge rather than on it. */
  isLifted: boolean
}) {
  const { episodePlayer: strings } = useMessages()
  const duration = Math.max(Math.round(player.durationSeconds), 1)
  return (
    <SeekSlider
      label={strings.position}
      value={Math.min(Math.round(player.positionSeconds), duration)}
      max={duration}
      isDisabled={player.status === 'failed' || player.durationSeconds <= 0}
      resetKey={String(player.episodeNumber)}
      valueText={(shown) => strings.positionValue(clock(shown), clock(player.durationSeconds - shown))}
      onSeek={(seconds) => {
        events.handleSeek(seconds)
      }}
      className={cn('absolute gap-0', isLifted ? 'inset-x-6 bottom-5' : 'inset-x-0 bottom-0')}
      inputClassName="block h-1.5 accent-episode-stage-accent hover:h-2"
    >
      {(shown) => (
        <p
          aria-hidden
          className={cn(
            'pointer-events-none absolute bottom-6 left-5 text-sm font-semibold text-white tabular-nums transition-opacity duration-200',
            isTimeShown ? 'opacity-100' : 'opacity-0',
          )}
        >
          {clock(shown)} <span className="font-normal text-episode-stage-muted">/ {clock(player.durationSeconds)}</span>
        </p>
      )}
    </SeekSlider>
  )
}

/** The stage's controls: leave, subtitles and settings at the top, playback in the middle, time and full screen below. */
function StageControls({
  player,
  events,
  actions,
  onAutoPlayToggle,
}: {
  player: EpisodePlayer
  events: EpisodePlayerEvents
  actions: StageActions
  onAutoPlayToggle: () => void
}) {
  const { episodePlayer: strings } = useMessages()
  // Why: a card over the stage (loading, a failure, the end) has its own buttons; the way out stays above it.
  const isCovered = isShowingStatusOverlay(player)
  const { fullScreen } = actions
  // Why: the top and bottom rows span the stage's width, so only their buttons take a press; the rest of each row lets
  // it through to what lies under it (a covering card's buttons on a small stage, the timeline's elements).
  return (
    <>
      <div className="pointer-events-none absolute inset-x-3 top-3 flex items-center gap-1">
        <StageIconButton
          label={strings.minimize}
          onClick={() => {
            exitFullScreen()
            actions.onMinimize()
          }}
        >
          <ChevronDown aria-hidden />
        </StageIconButton>
        <span className="flex-1" />
        <AutoPlaySwitch isOn={player.isAutoPlayNextEnabled} onToggle={onAutoPlayToggle} />
        <StageIconButton
          label={player.isSubtitlesEnabled ? strings.subtitlesOn : strings.subtitlesOff}
          onClick={() => {
            events.handleSubtitlesToggle(!player.isSubtitlesEnabled)
          }}
        >
          {player.isSubtitlesEnabled ? <Captions aria-hidden /> : <CaptionsOff aria-hidden />}
        </StageIconButton>
        <StageIconButton
          label={strings.settings}
          onClick={() => {
            exitFullScreen()
            events.handleSheetOpen('settings')
          }}
        >
          <Settings aria-hidden />
        </StageIconButton>
      </div>
      {!isCovered && (
        <div className="absolute inset-0 m-auto flex h-fit w-fit items-center gap-10 sm:gap-14">
          <EpisodeStepButton
            label={strings.previousEpisode}
            isEnabled={player.hasPreviousEpisode}
            onClick={() => {
              events.handlePreviousEpisodeClick()
            }}
          >
            <SkipBack aria-hidden />
          </EpisodeStepButton>
          <PlayPauseButton status={player.status} events={events} />
          <EpisodeStepButton
            label={strings.nextEpisode}
            isEnabled={player.nextEpisode != null}
            onClick={() => {
              events.handleNextEpisodeClick()
            }}
          >
            <SkipForward aria-hidden />
          </EpisodeStepButton>
        </div>
      )}
      <div
        className={cn(
          'pointer-events-none absolute inset-x-3 flex items-center gap-2 pl-2',
          fullScreen.isFullScreen ? 'bottom-10' : 'bottom-3',
        )}
      >
        <span className="flex-1" />
        {fullScreen.isSupported && (
          <StageIconButton
            label={fullScreen.isFullScreen ? strings.exitFullScreen : strings.fullScreen}
            onClick={fullScreen.toggle}
          >
            {fullScreen.isFullScreen ? <Minimize aria-hidden /> : <Maximize aria-hidden />}
          </StageIconButton>
        )}
      </div>
    </>
  )
}

/**
 * The right-click menu of the stage (board desktopMenu): copying the episode's link, as it is or at this moment, then the
 * player's commands with their keys, then the episode's. Outside the stage the browser keeps its own menu.
 */
function StageMenu({
  player,
  events,
  actions,
  children,
  onOpenChange,
}: {
  player: EpisodePlayer
  events: EpisodePlayerEvents
  actions: StageActions
  children: ReactNode
  onOpenChange: (isOpen: boolean) => void
}) {
  const { episodePlayer: strings, episodes } = useMessages()
  const firstChapter = player.firstChapter
  const reference = firstChapter == null ? null : chaptersText(player.bookName, firstChapter, firstChapter, strings)
  const showMessage = useRootSnackbar()
  // Why: the moment the menu opened on, so its label and the link it copies don't move on while the person reads it.
  const [moment, setMoment] = useState<{ link: string; seconds: number } | null>(null)
  // Why: the menu closes as it copies, so the snackbar says whether the link reached the clipboard.
  const copyLink = (link: string, hasStartTime: boolean) => {
    void copyText(link).then((isDone) => {
      showMessage(isDone ? strings.linkCopied : strings.linkCopyFailed)
      if (isDone) events.handleLinkShare(player.episodeNumber, 'copy', 'context_menu', hasStartTime)
    })
  }
  return (
    <ContextMenu
      onOpenChange={(isOpen) => {
        const link = player.shareLinkAtPosition
        setMoment(isOpen && link != null ? { link, seconds: player.positionSeconds } : null)
        onOpenChange(isOpen)
      }}
    >
      <ContextMenuTrigger asChild>{children}</ContextMenuTrigger>
      {/* Why: in the full screen only the stage is drawn, so the menu opens inside it. */}
      <ContextMenuContent
        className="w-64"
        container={actions.fullScreen.isFullScreen ? document.fullscreenElement : undefined}
      >
        <ContextMenuGroup>
          <ContextMenuLabel className="sr-only">{strings.linkActions}</ContextMenuLabel>
          <ContextMenuItem
            onSelect={() => {
              copyLink(player.shareLink, false)
            }}
          >
            <Link aria-hidden />
            {strings.copyLink}
          </ContextMenuItem>
          {moment !== null && (
            <ContextMenuItem
              onSelect={() => {
                copyLink(moment.link, true)
              }}
            >
              <Clock aria-hidden />
              {strings.copyLinkAt(clock(moment.seconds))}
            </ContextMenuItem>
          )}
        </ContextMenuGroup>
        <ContextMenuSeparator />
        <ContextMenuGroup>
          <ContextMenuLabel className="sr-only">{strings.controlsShortcuts}</ContextMenuLabel>
          <ContextMenuItem
            onSelect={() => {
              exitFullScreen()
              actions.onMinimize()
            }}
          >
            <ChevronDown aria-hidden />
            {strings.minimize}
            <ContextMenuShortcut>I</ContextMenuShortcut>
          </ContextMenuItem>
          {actions.fullScreen.isSupported && (
            <ContextMenuItem onSelect={actions.fullScreen.toggle}>
              {actions.fullScreen.isFullScreen ? <Minimize aria-hidden /> : <Maximize aria-hidden />}
              {actions.fullScreen.isFullScreen ? strings.exitFullScreen : strings.fullScreen}
              <ContextMenuShortcut>F</ContextMenuShortcut>
            </ContextMenuItem>
          )}
          <ContextMenuItem
            onSelect={() => {
              events.handleAudioOnlyToggle(!player.isAudioOnly)
            }}
          >
            <AudioLines aria-hidden />
            {strings.audioOnly}
            {player.isAudioOnly && (
              <ContextMenuShortcut>
                <Check aria-hidden className="size-4" />
              </ContextMenuShortcut>
            )}
          </ContextMenuItem>
          <ContextMenuItem
            onSelect={() => {
              events.handleSubtitlesToggle(!player.isSubtitlesEnabled)
            }}
          >
            {player.isSubtitlesEnabled ? <CaptionsOff aria-hidden /> : <Captions aria-hidden />}
            {player.isSubtitlesEnabled ? strings.hideSubtitles : strings.showSubtitles}
            <ContextMenuShortcut>C</ContextMenuShortcut>
          </ContextMenuItem>
          <ContextMenuItem
            onSelect={() => {
              exitFullScreen()
              if (player.isTranscriptOpen) events.handleTranscriptClose()
              else events.handleTranscriptOpen()
            }}
          >
            <TextQuote aria-hidden />
            {player.isTranscriptOpen ? strings.closeTranscript : strings.openTranscript}
            <ContextMenuShortcut>T</ContextMenuShortcut>
          </ContextMenuItem>
        </ContextMenuGroup>
        <ContextMenuSeparator />
        <ContextMenuGroup>
          <ContextMenuLabel className="sr-only">{strings.episodeActions}</ContextMenuLabel>
          <ContextMenuItem
            onSelect={() => {
              events.handleFinishedToggle(player.episodeNumber, !player.isFinished)
            }}
          >
            <Check aria-hidden />
            {player.isFinished ? episodes.markNotListened : episodes.markListened}
          </ContextMenuItem>
          {reference !== null && (
            <ContextMenuItem
              onSelect={() => {
                exitFullScreen()
                events.handleReferenceClick(reference)
              }}
            >
              <BookOpen aria-hidden />
              {strings.openReference(reference)}
            </ContextMenuItem>
          )}
        </ContextMenuGroup>
      </ContextMenuContent>
    </ContextMenu>
  )
}

/** What the stage shows with "Audio only" on: the episode's cover, dimmed, and the words saying so. */
function AudioOnlyCover({ player }: { player: EpisodePlayer }) {
  const { episodePlayer: strings } = useMessages()
  const cover = player.episodes.find((row) => row.number === player.episodeNumber)?.thumbnailUrl
  return (
    <div className="absolute inset-0">
      {cover && <img src={cover} alt="" draggable={false} className="absolute inset-0 size-full object-cover opacity-40" />}
      <p className="absolute top-[22%] inset-x-0 flex items-center justify-center gap-2 text-sm font-semibold text-white">
        <AudioLines aria-hidden className="size-4 text-episode-stage-accent" />
        {strings.audioOnly}
      </p>
    </div>
  )
}

const SKIP_SECONDS = 10

/** Which third of the stage a double click landed in: the left goes back, the right forward, the middle nothing. */
function skipSide(event: React.MouseEvent<HTMLElement>): 'back' | 'forward' | null {
  const box = event.currentTarget.getBoundingClientRect()
  if (box.width <= 0) return null
  const share = (event.clientX - box.left) / box.width
  if (share < 1 / 3) return 'back'
  if (share > 2 / 3) return 'forward'
  return null
}

/**
 * The 16:9 stage of the watch page: the episode's scenes and the elements the timeline shows over them, who speaks, the
 * subtitle, the controls over them all and the position along the bottom edge. A card covers it while it loads, after a
 * failure and at the end; "Audio only" shows the cover instead of the scenes. A double click on either side skips 10
 * seconds, with "-10" or "+10" on that side; the right click opens the stage's menu. The browser's full screen shows it
 * alone, with the position only while the controls show.
 */
export function EpisodePlayerStage({
  player,
  events,
  actions,
  fullScreenRef,
  className,
}: {
  player: EpisodePlayer
  events: EpisodePlayerEvents
  actions: StageActions
  /** The element the browser's full screen shows: the stage. */
  fullScreenRef: RefObject<HTMLDivElement | null>
  className?: string
}) {
  const { episodePlayer: strings } = useMessages()
  const isMotionReduced = useMediaQuery('(prefers-reduced-motion: reduce)')
  const { fullScreen } = actions
  const isCovered = isShowingStatusOverlay(player)
  // Why: the menu opens outside the stage, so neither the pointer leaving for it nor the countdown hides the controls.
  const [isMenuOpen, setIsMenuOpen] = useState(false)
  const controls = useStageControls(player.status === 'playing', isMenuOpen)
  // Why: a press focuses what it lands on (the position slider keeps it after a drag), which isn't the keyboard's focus.
  const isPressing = useRef(false)
  const lastMoveAt = useRef(Number.NEGATIVE_INFINITY)
  const elements = player.isAudioOnly ? [] : (player.frame?.elements ?? [])
  const isSkippable = canSkip(player.status)
  const [skipFeedback, setSkipFeedback] = useState<SkipFeedback | null>(null)
  const [autoPlayFeedback, setAutoPlayFeedback] = useState<{ isOn: boolean; id: number } | null>(null)
  useEffect(() => {
    if (skipFeedback === null) return
    const timer = window.setTimeout(() => {
      setSkipFeedback(null)
    }, SKIP_FEEDBACK_MS)
    return () => {
      window.clearTimeout(timer)
    }
  }, [skipFeedback])
  useEffect(() => {
    if (autoPlayFeedback === null) return
    const timer = window.setTimeout(() => {
      setAutoPlayFeedback(null)
    }, AUTOPLAY_FEEDBACK_MS)
    return () => {
      window.clearTimeout(timer)
    }
  }, [autoPlayFeedback])
  return (
    <div
      ref={fullScreenRef}
      className={cn(fullScreen.isFullScreen && 'flex items-center justify-center bg-black', className)}
    >
      {/* Why: the browser's full screen shows the stage alone, so a copied link's message shows inside it. */}
      {fullScreen.isFullScreen && <RootSnackbarHost />}
      <StageMenu
        player={player}
        events={events}
        actions={actions}
        onOpenChange={(isOpen) => {
          setIsMenuOpen(isOpen)
          // Why: once it closes, the controls stay for their 3 s rather than staying hidden until the next move.
          controls.show()
        }}
      >
        <div
          role="region"
          aria-label={player.title}
          className={cn(
            '@container relative aspect-video w-full overflow-hidden bg-episode-stage select-none',
            fullScreen.isFullScreen ? 'max-w-[calc(100vh*16/9)]' : 'md:rounded-xl',
            !controls.isShown && 'cursor-none',
          )}
          onPointerMove={(event) => {
            if (event.pointerType !== 'mouse') return
            if (controls.isShown && event.timeStamp - lastMoveAt.current < MOVE_RESTART_MS) return
            lastMoveAt.current = event.timeStamp
            controls.show()
          }}
          onPointerLeave={(event) => {
            if (event.pointerType === 'mouse') controls.hide()
          }}
          onPointerDown={(event) => {
            isPressing.current = true
            // Why: a press on a control counts as a move, so the countdown doesn't hide them mid-use.
            if ((event.target as Element).closest('button, input')) controls.show()
          }}
          onPointerUp={() => {
            isPressing.current = false
          }}
          onPointerCancel={() => {
            isPressing.current = false
          }}
          onClick={(event) => {
            // Why: a tap anywhere but on a control or a card's button shows or hides the controls: a touch screen has no
            // hover, and the timeline's elements cover most of the picture.
            // Why: the clicks of a double click skip 10 s; toggling on each would hide and show the controls around it.
            if (event.detail > 1 || isCovered || (event.target as Element).closest('button, input, a')) return
            if (controls.isShown && player.status === 'playing') controls.hide()
            else controls.show()
          }}
          onDoubleClick={(event) => {
            if (!isSkippable || (event.target as Element).closest('button, input')) return
            const side = skipSide(event)
            if (side === null) return
            if (side === 'back') events.handleSkipBackwardClick()
            else events.handleSkipForwardClick()
            setSkipFeedback((previous) => ({
              side,
              seconds: (previous?.side === side ? previous.seconds : 0) + SKIP_SECONDS,
              id: (previous?.id ?? 0) + 1,
            }))
          }}
          onFocus={() => {
            const isFromPress = isPressing.current
            isPressing.current = false
            if (!isFromPress) controls.setHasFocus(true)
          }}
          onBlur={(event) => {
            if (!event.currentTarget.contains(event.relatedTarget)) controls.setHasFocus(false)
          }}
        >
          <div aria-hidden data-stage-surface className="absolute inset-0 overflow-hidden">
            {player.isAudioOnly ? (
              <AudioOnlyCover player={player} />
            ) : (
              player.frame?.scenes.map((scene) => (
                <SceneImage key={sceneKey(scene)} scene={scene} isMotionReduced={isMotionReduced} />
              ))
            )}
            <div className="absolute inset-0 bg-[radial-gradient(ellipse_at_center,transparent_55%,rgb(0_0_0/0.55)_100%)]" />
          </div>
          {elements.length > 0 && (
            <StageFit className="inset-[3cqw]">
              <EpisodeStageElements
                elements={elements}
                onReferenceClick={(reference) => {
                  exitFullScreen()
                  events.handleReferenceClick(reference)
                }}
              />
            </StageFit>
          )}
          {player.speakerName && !player.isAudioOnly && (
            <p
              className={cn(
                'absolute left-[1.6cqw] transition-[top] duration-200',
                controls.isShown && !isCovered ? 'top-16' : 'top-[1.6cqw]',
                'flex items-center gap-1.5 rounded-full bg-black/45 px-2.5 py-1 text-xs font-medium text-white',
              )}
            >
              <AudioLines aria-hidden className="size-3.5 text-episode-stage-accent" />
              {/* Why: the wave already says who speaks, so the chip shows the name alone; a screen reader hears it all. */}
              <span aria-hidden>{player.speakerName}</span>
              <span className="sr-only">{strings.speaking(player.speakerName)}</span>
            </p>
          )}
          {/* Why: the controls dim the picture, not the subtitle, which moves up out of their way instead. */}
          {!isCovered && (
            <div
              aria-hidden
              className={cn(
                'pointer-events-none absolute inset-0 bg-black/45 transition-opacity duration-200',
                controls.isShown ? 'opacity-100' : 'opacity-0',
              )}
            />
          )}
          {player.subtitle && !player.isAudioOnly && (
            <div
              className={cn(
                'pointer-events-none absolute inset-x-[2cqw] transition-[bottom] duration-200',
                controls.isShown && !isCovered ? 'bottom-14' : 'bottom-[3cqw]',
              )}
            >
              <StageSubtitle subtitle={player.subtitle} />
            </div>
          )}
          {isCovered && (
            <div className="absolute inset-0 bg-black/62 animate-in fade-in duration-300">
              <StageFit className="inset-0">
                <EpisodeStatusCard player={player} events={events} onBeforeLeave={exitFullScreen} />
              </StageFit>
            </div>
          )}
          <div
            className={cn(
              'transition-opacity duration-200',
              controls.isShown || isCovered ? 'opacity-100' : 'pointer-events-none opacity-0',
            )}
            inert={!controls.isShown && !isCovered}
          >
            <StageControls
              player={player}
              events={events}
              actions={actions}
              onAutoPlayToggle={() => {
                const isOn = !player.isAutoPlayNextEnabled
                events.handleAutoPlayNextToggle(isOn)
                setAutoPlayFeedback((previous) => ({ isOn, id: (previous?.id ?? 0) + 1 }))
              }}
            />
          </div>
          {skipFeedback !== null && (
            <p
              key={skipFeedback.id}
              aria-hidden
              className={cn(
                'pointer-events-none absolute inset-y-0 flex w-1/3 items-center justify-center gap-1 text-xl font-bold text-white tabular-nums drop-shadow-md animate-in fade-in duration-150',
                skipFeedback.side === 'back' ? 'left-0' : 'right-0',
              )}
            >
              {skipFeedback.side === 'back' && <ChevronsLeft aria-hidden className="size-6" />}
              {skipFeedback.side === 'back' ? `-${String(skipFeedback.seconds)}` : `+${String(skipFeedback.seconds)}`}
              {skipFeedback.side === 'forward' && <ChevronsRight aria-hidden className="size-6" />}
            </p>
          )}
          {/* Why: always there, so a screen reader announces the text when it changes rather than miss a filled one. */}
          <p
            role="status"
            className={cn(
              'pointer-events-none absolute inset-x-0 top-16 text-center text-sm font-semibold text-white drop-shadow-md transition-opacity duration-150',
              autoPlayFeedback === null ? 'opacity-0' : 'opacity-100',
            )}
          >
            {autoPlayFeedback === null ? '' : autoPlayFeedback.isOn ? strings.autoplayOn : strings.autoplayOff}
          </p>
          {/* Why: full screen shows the position only with the controls, lifted off the screen's edge. */}
          {(!fullScreen.isFullScreen || controls.isShown || isCovered) && (
            <StageProgress
              player={player}
              events={events}
              isTimeShown={controls.isShown && !isCovered}
              isLifted={fullScreen.isFullScreen}
            />
          )}
        </div>
      </StageMenu>
    </div>
  )
}
