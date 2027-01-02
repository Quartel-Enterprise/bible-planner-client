import { Captions, CaptionsOff, ChevronDown, Maximize, Minimize, Settings, SkipBack, SkipForward } from 'lucide-react'
import type { MouseEvent, ReactNode, Ref } from 'react'

import { SeekSlider } from '@/components/SeekSlider'
import { SkipBubble } from '@/components/SkipBubble'
import { useMessages } from '@/i18n/I18nProvider'
import { useMediaQuery } from '@/lib/useMediaQuery'
import type { SkipRun } from '@/lib/useSkipRun'
import { cn } from '@/lib/utils'
import {
  AutoPlaySwitch,
  EpisodeStepButton,
  LargePlayPauseButton,
  PlayPauseIcon,
  StageIconButton,
  TheaterModeIcon,
} from './EpisodeStageButtons'
import { MuteButton, StageVolume } from './EpisodeStageVolume'
import { useEpisodeVolume } from './episodeVolume'
import { exitFullScreen } from './fullScreen'
import type { EpisodePlayer, EpisodePlayerEvents } from './model'
import { clock, isShowingStatusOverlay } from './playerFormat'
import type { FullScreen, StageActions } from './stageActions'

interface ControlsProps {
  player: EpisodePlayer
  events: EpisodePlayerEvents
  actions: StageActions
  onAutoPlayToggle: () => void
}

function MinimizeButton({ actions }: { actions: StageActions }) {
  const { episodePlayer: strings } = useMessages()
  return (
    <StageIconButton
      label={strings.minimize}
      shortcut="minimize"
      onClick={() => {
        exitFullScreen()
        actions.onMinimize()
      }}
    >
      <ChevronDown aria-hidden />
    </StageIconButton>
  )
}

function SubtitlesButton({
  player,
  events,
  className,
}: {
  player: EpisodePlayer
  events: EpisodePlayerEvents
  className?: string
}) {
  const { episodePlayer: strings } = useMessages()
  return (
    <StageIconButton
      label={player.isSubtitlesEnabled ? strings.subtitlesOn : strings.subtitlesOff}
      shortcut="subtitles"
      className={className}
      onClick={() => {
        events.handleSubtitlesToggle(!player.isSubtitlesEnabled)
      }}
    >
      {player.isSubtitlesEnabled ? <Captions aria-hidden /> : <CaptionsOff aria-hidden />}
    </StageIconButton>
  )
}

function FullScreenButton({ fullScreen, className }: { fullScreen: FullScreen; className?: string }) {
  const { episodePlayer: strings } = useMessages()
  if (!fullScreen.isSupported) return null
  return (
    <StageIconButton
      label={fullScreen.isFullScreen ? strings.exitFullScreen : strings.fullScreen}
      shortcut="full_screen"
      className={className}
      onClick={fullScreen.toggle}
    >
      {fullScreen.isFullScreen ? <Minimize aria-hidden /> : <Maximize aria-hidden />}
    </StageIconButton>
  )
}

export function StageTime({ shown, duration }: { shown: number; duration: number }) {
  return (
    <>
      {clock(shown)} <span className="font-normal text-episode-stage-muted">/ {clock(duration)}</span>
    </>
  )
}

/** The seconds skipped, in the color of the stage's bar. */
const STAGE_SKIP_BUBBLE = 'bg-episode-stage-accent text-episode-stage'

/** The position, which seeks where it is let go; under it what a layout draws with the time, the dragged one while dragging. */
export function StageProgress({
  player,
  events,
  className,
  skipRun,
  skipRunClassName,
  inputClassName,
  children,
}: {
  player: EpisodePlayer
  events: EpisodePlayerEvents
  className: string
  skipRun: SkipRun | null
  skipRunClassName?: string
  inputClassName?: string
  children: (shown: number) => ReactNode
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
      className={cn('absolute gap-0', className)}
      skipRun={skipRun}
      skipRunClassName={cn(STAGE_SKIP_BUBBLE, skipRunClassName)}
      inputClassName={cn('block h-1.5 accent-episode-stage-accent hover:h-2', inputClassName)}
    >
      {children}
    </SeekSlider>
  )
}

/** The position alone, to look at, while a key skips and the controls are hidden. */
export function StageSkipProgress({ player, run }: { player: EpisodePlayer; run: SkipRun }) {
  const fraction = player.durationSeconds > 0 ? Math.min(player.positionSeconds / player.durationSeconds, 1) : 0
  return (
    <div aria-hidden className="pointer-events-none absolute inset-x-3 bottom-4 h-1 rounded-full bg-white/30">
      <div
        className="h-full rounded-full bg-episode-stage-accent"
        style={{ width: `${String(fraction * 100)}%` }}
      />
      <SkipBubble run={run} fraction={fraction} className={STAGE_SKIP_BUBBLE} />
    </div>
  )
}

/** The touch layout's position along the stage's bottom edge, always in view, with the time above it while the controls show. */
export function TouchStageProgress({
  player,
  events,
  isTimeShown,
  isLifted,
  skipRun,
}: {
  player: EpisodePlayer
  events: EpisodePlayerEvents
  isTimeShown: boolean
  /** Full screen, where the bar sits off the screen's edge rather than on it. */
  isLifted: boolean
  skipRun: SkipRun | null
}) {
  return (
    <StageProgress
      player={player}
      events={events}
      className={isLifted ? 'inset-x-6 bottom-5' : 'inset-x-0 bottom-0'}
      skipRun={skipRun}
      // Why: on the stage's edge, which cuts what goes past it, the bubble stands on the bar.
      skipRunClassName={isLifted ? undefined : 'top-auto bottom-0 translate-y-0'}
    >
      {(shown) => (
        <p
          aria-hidden
          className={cn(
            'pointer-events-none absolute bottom-6 left-5 text-sm font-semibold text-white tabular-nums transition-opacity duration-200',
            isTimeShown ? 'opacity-100' : 'opacity-0',
          )}
        >
          <StageTime shown={shown} duration={player.durationSeconds} />
        </p>
      )}
    </StageProgress>
  )
}

/** A phone's controls: leave, subtitles and settings at the top, playback large in the middle, full screen below. */
export function TouchStageControls({ player, events, actions, onAutoPlayToggle }: ControlsProps) {
  const { episodePlayer: strings } = useMessages()
  const { isMuted } = useEpisodeVolume()
  const hasMouse = useMediaQuery('(pointer: fine)')
  const { fullScreen } = actions
  // Why: a card over the stage (loading, a failure, the end) has its own buttons; the way out stays above it.
  const isCovered = isShowingStatusOverlay(player)
  // Why: the top and bottom rows span the stage's width, so only their buttons take a press; the rest of each row lets
  // it through to what lies under it (a covering card's buttons on a small stage, the timeline's elements).
  return (
    <>
      <div className="pointer-events-none absolute inset-x-3 top-3 flex items-center gap-1">
        <MinimizeButton actions={actions} />
        <span className="flex-1" />
        {/* Why: a phone has its own volume, unlike a computer's window this narrow; an episode muted in a wider window
            needs its way back in both. */}
        {hasMouse ? (
          <StageVolume events={events} />
        ) : (
          isMuted && <MuteButton events={events} />
        )}
        <AutoPlaySwitch isOn={player.isAutoPlayNextEnabled} onToggle={onAutoPlayToggle} />
        <SubtitlesButton player={player} events={events} />
        <StageIconButton
          label={strings.settings}
          onClick={() => {
            // Why: the settings open as a drawer of the page, which the full screen doesn't draw.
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
          <LargePlayPauseButton status={player.status} events={events} />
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
          'pointer-events-none absolute inset-x-3 flex items-center justify-end',
          fullScreen.isFullScreen ? 'bottom-10' : 'bottom-3',
        )}
      >
        <FullScreenButton fullScreen={fullScreen} />
      </div>
    </>
  )
}

/** The bar's buttons, smaller on the narrow stage a small desktop window leaves beside the series. */
const BAR_BUTTON = 'size-10 @max-[34rem]:size-8 @max-[34rem]:[&_svg]:size-4.5'
const BAR_GROUP = 'flex items-center rounded-full bg-episode-stage/55'

/**
 * The controls from the tablet's width up, as a video site draws them: the position over one bar, with playback, the
 * volume and the time on the left, and autoplay, subtitles, settings, the theater mode and the full screen on the
 * right. The way to the mini player stays at the top.
 */
export function StageBar({
  player,
  events,
  actions,
  onAutoPlayToggle,
  settingsRef,
  isSettingsOpen,
  onSettingsClick,
}: ControlsProps & {
  settingsRef: Ref<HTMLButtonElement>
  isSettingsOpen: boolean
  onSettingsClick: (event: MouseEvent<HTMLButtonElement>) => void
}) {
  const { episodePlayer: strings } = useMessages()
  const isCovered = isShowingStatusOverlay(player)
  const { theater } = actions
  return (
    <>
      <div className="pointer-events-none absolute top-2 left-2">
        <MinimizeButton actions={actions} />
      </div>
      <StageProgress player={player} events={events} className="inset-x-3 bottom-2" skipRun={actions.keySkips.run}>
        {(shown) => (
          <div className="pointer-events-none flex items-center gap-2 pt-2 @max-[34rem]:gap-1 @max-[34rem]:pt-1">
            {!isCovered && (
              <div className={BAR_GROUP}>
                <StageIconButton
                  label={strings.previousEpisode}
                  isDisabled={!player.hasPreviousEpisode}
                  className={cn(BAR_BUTTON, '[&_svg]:fill-current @max-[28rem]:hidden')}
                  onClick={() => {
                    events.handlePreviousEpisodeClick()
                  }}
                >
                  <SkipBack aria-hidden />
                </StageIconButton>
                <StageIconButton
                  label={player.status === 'playing' ? strings.pause : strings.play}
                  aria-busy={player.status === 'loading'}
                  className={cn(BAR_BUTTON, '[&_svg]:size-6')}
                  onClick={() => {
                    events.handlePlayPauseClick()
                  }}
                >
                  <PlayPauseIcon status={player.status} />
                </StageIconButton>
                <StageIconButton
                  label={strings.nextEpisode}
                  isDisabled={player.nextEpisode == null}
                  className={cn(BAR_BUTTON, '[&_svg]:fill-current @max-[28rem]:hidden')}
                  onClick={() => {
                    events.handleNextEpisodeClick()
                  }}
                >
                  <SkipForward aria-hidden />
                </StageIconButton>
              </div>
            )}
            <div className={cn('peer/volume', BAR_GROUP)}>
              <StageVolume events={events} className={BAR_BUTTON} />
            </div>
            {/* Why: on a narrower stage the open volume slider takes the time's room, or it would push the full screen
                button out of the stage. */}
            {!isCovered && (
              <p
                aria-hidden
                className={cn(
                  BAR_GROUP,
                  '@max-[42rem]:peer-focus-within/volume:hidden @max-[42rem]:pointer-fine:peer-hover/volume:hidden',
                  'h-10 gap-1 px-3.5 text-sm font-semibold whitespace-nowrap text-white tabular-nums @max-[34rem]:h-8 @max-[34rem]:px-2 @max-[34rem]:text-xs',
                )}
              >
                <StageTime shown={shown} duration={player.durationSeconds} />
              </p>
            )}
            <span className="flex-1" />
            <div className={BAR_GROUP}>
              <AutoPlaySwitch
                isOn={player.isAutoPlayNextEnabled}
                className="h-10 @max-[34rem]:h-8"
                onToggle={onAutoPlayToggle}
              />
              <SubtitlesButton player={player} events={events} className={BAR_BUTTON} />
              <StageIconButton
                ref={settingsRef}
                label={strings.settings}
                aria-haspopup="dialog"
                aria-expanded={isSettingsOpen}
                className={BAR_BUTTON}
                onClick={onSettingsClick}
              >
                <Settings aria-hidden className={cn('transition-transform', isSettingsOpen && 'rotate-30')} />
              </StageIconButton>
              {theater !== null && (
                <StageIconButton
                  label={theater.isOn ? strings.exitTheaterMode : strings.theaterMode}
                  shortcut="theater_mode"
                  className={BAR_BUTTON}
                  onClick={theater.toggle}
                >
                  <TheaterModeIcon isOn={theater.isOn} />
                </StageIconButton>
              )}
              <FullScreenButton fullScreen={actions.fullScreen} className={BAR_BUTTON} />
            </div>
          </div>
        )}
      </StageProgress>
    </>
  )
}
