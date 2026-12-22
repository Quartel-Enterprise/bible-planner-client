import { AudioLines, ChevronsLeft, ChevronsRight, LoaderCircle } from 'lucide-react'
import { useCallback, useEffect, useRef, useState, type MouseEvent, type RefObject } from 'react'

import { RootSnackbarHost } from '@/components/RootSnackbar'
import { useMessages } from '@/i18n/I18nProvider'
import { onPointerRelease } from '@/lib/onPointerRelease'
import { useMediaQuery } from '@/lib/useMediaQuery'
import { cn } from '@/lib/utils'
import { StageBar, TouchStageControls, TouchStageProgress } from './EpisodeStageControls'
import { EpisodeStageElements } from './EpisodeStageElements'
import { EpisodeStageMenu } from './EpisodeStageMenu'
import { EpisodeStagePanel } from './EpisodeStagePanel'
import { SceneImage, StageFit, StageSubtitle } from './EpisodeStagePicture'
import { EpisodeStatusCard } from './EpisodeStageStatus'
import { exitFullScreen } from './fullScreen'
import type { EpisodePlayer, EpisodePlayerEvents } from './model'
import { canSkip, CONTROLS_HIDE_MS, DOUBLE_CLICK_MS, isSheetKey, isShowingStatusOverlay, sceneKey } from './playerFormat'
import type { StageActions } from './stageActions'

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
  // Why: playing again, by a key or the menu with no move, shows the controls for their 3 s rather than none. So does
  // closing the menu or the settings, whose gear also needs to be there to take the focus back.
  const [previous, setPrevious] = useState({ isPlaying, isHeld })
  if (previous.isPlaying !== isPlaying || previous.isHeld !== isHeld) {
    setPrevious({ isPlaying, isHeld })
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

/** How long the "-10" or "+10" of a double click and the "Autoplay is on" of the switch stay over the picture. */
const SKIP_FEEDBACK_MS = 700
const AUTOPLAY_FEEDBACK_MS = 1500

/** The seconds a run of double clicks on one side skipped, shown on that side until they stop. */
interface SkipFeedback {
  readonly side: 'back' | 'forward'
  readonly seconds: number
  readonly id: number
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
function skipSide(event: MouseEvent<HTMLElement>): 'back' | 'forward' | null {
  const box = event.currentTarget.getBoundingClientRect()
  if (box.width <= 0) return null
  const share = (event.clientX - box.left) / box.width
  if (share < 1 / 3) return 'back'
  if (share > 2 / 3) return 'forward'
  return null
}

/** What acts on its own on the stage: a press there is not one on the picture. */
const STAGE_CONTROLS = 'button, input, a, [role="dialog"]'

function isOnControl(target: EventTarget): boolean {
  return target instanceof Element && target.closest(STAGE_CONTROLS) !== null
}

/**
 * The 16:9 stage of the watch page: the episode's scenes and the elements the timeline shows over them, who speaks, the
 * subtitle, the controls over them all and the position along the bottom edge. A card covers it while it loads, after a
 * failure and at the end; "Audio only" shows the cover instead of the scenes. A double click on either side skips 10
 * seconds, with "-10" or "+10" on that side; the right click opens the stage's menu. The browser's full screen shows it
 * alone. A phone gets large buttons in the middle and shows or hides them with a tap; a wider window gets a video
 * site's bar, where the mouse's click plays or pauses, a double click in the middle goes full screen, and the settings
 * open over the picture.
 */
export function EpisodePlayerStage({
  player,
  events,
  actions,
  isTouch,
  fullScreenRef,
  className,
}: {
  player: EpisodePlayer
  events: EpisodePlayerEvents
  actions: StageActions
  /** A phone's layout, rather than a wider window's bar. */
  isTouch: boolean
  /** The element the browser's full screen shows: the stage. */
  fullScreenRef: RefObject<HTMLDivElement | null>
  className?: string
}) {
  const { episodePlayer: strings } = useMessages()
  const isMotionReduced = useMediaQuery('(prefers-reduced-motion: reduce)')
  const { fullScreen, theater } = actions
  const isTheater = theater?.isOn === true
  const isCovered = isShowingStatusOverlay(player)
  // Why: the menu opens outside the stage, so neither the pointer leaving for it nor the countdown hides the controls.
  const [isMenuOpen, setIsMenuOpen] = useState(false)
  const openPanel = !isTouch && isSheetKey(player.openSheet) ? player.openSheet : null
  // Why: a slider held still, or dragged past the stage's edge, keeps the controls it belongs to.
  const [isDragging, setIsDragging] = useState(false)
  const controls = useStageControls(player.status === 'playing', isMenuOpen || openPanel !== null || isDragging)
  const settingsRef = useRef<HTMLButtonElement>(null)
  const isPanelFromKeyboard = useRef(false)
  // Why: read at the press, since the press that closes the open settings must not play or pause too.
  const wasPanelOpen = useRef(false)
  const pointerType = useRef<string | null>(null)
  const playClickTimer = useRef<number | null>(null)
  const hasClickPlayed = useRef(false)
  const cancelPlayClick = useCallback(() => {
    if (playClickTimer.current !== null) window.clearTimeout(playClickTimer.current)
    playClickTimer.current = null
  }, [])
  useEffect(() => cancelPlayClick, [cancelPlayClick])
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
  const controlProps = {
    player,
    events,
    actions,
    onAutoPlayToggle: () => {
      const isOn = !player.isAutoPlayNextEnabled
      events.handleAutoPlayNextToggle(isOn)
      setAutoPlayFeedback((previous) => ({ isOn, id: (previous?.id ?? 0) + 1 }))
    },
  }
  return (
    <div
      ref={fullScreenRef}
      className={cn(
        fullScreen.isFullScreen && 'flex items-center justify-center bg-black',
        isTheater && 'flex justify-center overflow-hidden rounded-xl bg-black',
        className,
      )}
    >
      {/* Why: the browser's full screen shows the stage alone, so a copied link's message shows inside it. */}
      {fullScreen.isFullScreen && <RootSnackbarHost />}
      <EpisodeStageMenu
        player={player}
        events={events}
        actions={actions}
        onOpenChange={setIsMenuOpen}
      >
        <div
          role="region"
          aria-label={player.title}
          className={cn(
            '@container relative aspect-video w-full overflow-hidden bg-episode-stage select-none',
            fullScreen.isFullScreen ? 'max-w-[calc(100vh*16/9)]' : 'md:rounded-xl',
            // Why: a wide and short window would push the bar under its edge, so the video stops at the window's height.
            isTheater && 'max-w-[calc(max(100svh-var(--header-height,3.5rem)-4rem,20rem)*16/9)]',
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
            pointerType.current = event.pointerType
            wasPanelOpen.current = openPanel !== null
            // Why: a click on the picture waits to play or pause; one on a control, or the menu, right after it replaces it.
            if (event.button !== 0 || isOnControl(event.target)) cancelPlayClick()
            // Why: a press on a control counts as a move, so the countdown doesn't hide them mid-use.
            if ((event.target as Element).closest('button, input')) controls.show()
            if (event.target instanceof HTMLInputElement) setIsDragging(true)
            onPointerRelease(() => {
              isPressing.current = false
              setIsDragging(false)
            })
          }}
          onClick={(event) => {
            // Why: a tap anywhere but on a control or a card's button shows or hides the controls: a touch screen has no
            // hover, and the timeline's elements cover most of the picture.
            // Why: the clicks of a double click skip 10 s; toggling on each would hide and show the controls around it.
            if (event.detail > 1) {
              cancelPlayClick()
              // Why: a person's double click may be slower than the wait, whose click then already played or paused.
              // A second click on a control does its own thing, so the picture's play or pause stands.
              if (hasClickPlayed.current && !isOnControl(event.target)) events.handlePlayPauseClick()
            }
            hasClickPlayed.current = false
            if (event.detail > 1 || isCovered || wasPanelOpen.current || isOnControl(event.target)) return
            if (!isTouch && pointerType.current === 'mouse') {
              cancelPlayClick()
              playClickTimer.current = window.setTimeout(() => {
                hasClickPlayed.current = true
                events.handlePlayPauseClick()
              }, DOUBLE_CLICK_MS)
              return
            }
            if (controls.isShown && player.status === 'playing') controls.hide()
            else controls.show()
          }}
          onDoubleClick={(event) => {
            if (isCovered || isOnControl(event.target)) return
            const side = skipSide(event)
            if (side === null && !isTouch && fullScreen.isSupported) fullScreen.toggle()
            if (side === null || !isSkippable) return
            if (side === 'back') events.handleSkipBackwardClick()
            else events.handleSkipForwardClick()
            setSkipFeedback((previous) => ({
              side,
              seconds: (previous?.side === side ? previous.seconds : 0) + SKIP_SECONDS,
              id: (previous?.id ?? 0) + 1,
            }))
          }}
          onFocus={(event) => {
            const isFromPress = isPressing.current
            isPressing.current = false
            // Why: the settings hold the controls while they are open, and closing them takes their focus with no blur.
            if (event.target.closest('[role="dialog"]')) return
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
                'pointer-events-none absolute inset-0 transition-opacity duration-200',
                isTouch ? 'bg-black/45' : 'bg-linear-to-t from-black/70 via-transparent via-45% to-black/35',
                controls.isShown ? 'opacity-100' : 'opacity-0',
              )}
            />
          )}
          {/* Why: the bar stays under a card, right where the subtitle would drop to, so there the subtitle steps aside. */}
          {player.subtitle && !player.isAudioOnly && (isTouch || !isCovered) && (
            <div
              className={cn(
                'pointer-events-none absolute inset-x-[2cqw] transition-[bottom] duration-200',
                !controls.isShown || isCovered ? 'bottom-[3cqw]' : isTouch ? 'bottom-14' : 'bottom-20 @max-[34rem]:bottom-18',
              )}
            >
              <StageSubtitle subtitle={player.subtitle} />
            </div>
          )}
          {isCovered && (
            <div className="absolute inset-0 bg-black/62 animate-in fade-in duration-300">
              <StageFit className={isTouch ? 'inset-0' : 'inset-x-0 top-0 bottom-14'}>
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
            {isTouch ? (
              <TouchStageControls {...controlProps} />
            ) : (
              <StageBar
                {...controlProps}
                settingsRef={settingsRef}
                isSettingsOpen={openPanel !== null}
                onSettingsClick={(event) => {
                  isPanelFromKeyboard.current = event.detail === 0
                  if (openPanel === null) events.handleSheetOpen('settings')
                  else events.handleSheetDismiss()
                }}
              />
            )}
          </div>
          {!isTouch && !isCovered && player.status === 'loading' && (
            <LoaderCircle
              aria-hidden
              className="pointer-events-none absolute inset-0 m-auto size-10 animate-spin text-white drop-shadow-md"
            />
          )}
          {openPanel !== null && (
            <EpisodeStagePanel
              sheet={openPanel}
              player={player}
              events={events}
              settingsRef={settingsRef}
              isFocusReturned={() => isPanelFromKeyboard.current}
            />
          )}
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
          {isTouch && (!fullScreen.isFullScreen || controls.isShown || isCovered) && (
            <TouchStageProgress
              player={player}
              events={events}
              isTimeShown={controls.isShown && !isCovered}
              isLifted={fullScreen.isFullScreen}
            />
          )}
        </div>
      </EpisodeStageMenu>
    </div>
  )
}
