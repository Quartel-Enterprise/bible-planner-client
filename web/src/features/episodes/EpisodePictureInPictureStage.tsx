import { RotateCcw, RotateCw, SkipForward } from 'lucide-react'
import type { ReactNode } from 'react'

import { useMessages } from '@/i18n/I18nProvider'
import { useMediaQuery } from '@/lib/useMediaQuery'
import { cn } from '@/lib/utils'
import { PlaybackActionIcon, StageIconButton } from './EpisodeStageButtons'
import { StageProgress, StageTime } from './EpisodeStageControls'
import { EpisodeStageElements } from './EpisodeStageElements'
import { SceneImage, StageFit, StageSubtitle } from './EpisodeStagePicture'
import { toggleEpisodeMute } from './episodeVolume'
import type { EpisodePictureInPictureControl, EpisodePlayer, EpisodePlayerEvents } from './model'
import { canSkip, playbackActionLabel, sceneKey } from './playerFormat'
import { usePlayerShortcuts } from './usePlayerShortcuts'

/** The 10 seconds a skip button moves by, written inside its arrow. */
function SkipIcon({ children }: { children: ReactNode }) {
  return (
    <>
      {children}
      <span aria-hidden className="absolute text-[0.5rem] font-bold">
        10
      </span>
    </>
  )
}

/** A playing video hides what this is on until the pointer is over the window or the keyboard is in it. */
const SHOWN_ON_HOVER =
  'opacity-0 transition-opacity duration-200 group-hover:opacity-100 group-has-[:focus-visible]:opacity-100'

/** The subtitle rises over the position while the controls show; a small window has room for one of them at a time. */
const SUBTITLE_WHILE_PLAYING = cn(
  'bottom-[3cqw] group-hover:bottom-12 group-has-[:focus-visible]:bottom-12',
  '@max-[28rem]:group-hover:opacity-0 @max-[28rem]:group-has-[:focus-visible]:opacity-0',
)

/**
 * The stage in the Picture-in-Picture window: the scenes, what the timeline shows over them and the subtitle, larger
 * for a small window, with back and forward 10 seconds, play or pause and the next episode over them, and the position
 * along the bottom. A locked next episode isn't offered and references don't open, as both lead to the hidden tab.
 */
export function EpisodePictureInPictureStage({
  player,
  events,
  keySource,
}: {
  player: EpisodePlayer
  events: EpisodePlayerEvents
  /** The window it is drawn in, which gets the keys pressed there. */
  keySource: Window
}) {
  const { episodePlayer: strings } = useMessages()
  const isMotionReduced = useMediaQuery('(prefers-reduced-motion: reduce)')
  const elements = player.frame?.elements ?? []
  const isPlaying = player.status === 'playing'
  const send = (control: EpisodePictureInPictureControl) => () => {
    events.handlePictureInPictureControlClick(control)
  }
  // Why: retry and replay are the page's own, which tell them from a play.
  const playPauseRetryOrReplay = () => {
    if (player.status === 'failed') events.handleRetryClick()
    else if (player.status === 'ended') events.handleReplayClick()
    else events.handlePictureInPictureControlClick('play_pause')
  }
  // Why: the other letters open or widen something in the tab behind.
  usePlayerShortcuts(
    true,
    canSkip(player.status),
    {
      onPlayPause: playPauseRetryOrReplay,
      onSkipBackward: send('skip_backward'),
      onSkipForward: send('skip_forward'),
      letters: {
        c: () => {
          events.handleSubtitlesToggle(!player.isSubtitlesEnabled)
        },
        m: () => {
          toggleEpisodeMute(events)
        },
      },
    },
    keySource,
  )
  return (
    <div className="group flex h-svh items-center justify-center bg-black font-sans">
      <div
        role="region"
        aria-label={player.title}
        className="@container relative aspect-video w-full max-w-[calc(100svh*16/9)] overflow-hidden bg-episode-stage select-none"
      >
        <div aria-hidden className="absolute inset-0 overflow-hidden">
          {player.frame?.scenes.map((scene) => (
            <SceneImage key={sceneKey(scene)} scene={scene} isMotionReduced={isMotionReduced} />
          ))}
          <div className="absolute inset-0 bg-[radial-gradient(ellipse_at_center,transparent_55%,rgb(0_0_0/0.55)_100%)]" />
        </div>
        {elements.length > 0 && (
          <div inert>
            <StageFit className="inset-[3cqw]">
              <EpisodeStageElements elements={elements} onReferenceClick={() => undefined} />
            </StageFit>
          </div>
        )}
        <div className={cn('absolute inset-0 bg-black/45', isPlaying && SHOWN_ON_HOVER)}>
          <div className="absolute inset-0 m-auto flex h-fit w-fit items-center gap-3">
            <StageIconButton
              label={strings.skipBackward}
              isDisabled={!canSkip(player.status)}
              className="[&_svg]:size-7"
              onClick={send('skip_backward')}
            >
              <SkipIcon>
                <RotateCcw aria-hidden />
              </SkipIcon>
            </StageIconButton>
            <StageIconButton
              label={playbackActionLabel(player.status, strings)}
              isDisabled={player.status === 'loading'}
              aria-busy={player.status === 'loading'}
              className="size-14 bg-episode-stage/60 [&_svg]:size-7"
              onClick={playPauseRetryOrReplay}
            >
              <PlaybackActionIcon status={player.status} />
            </StageIconButton>
            <StageIconButton
              label={strings.skipForward}
              isDisabled={!canSkip(player.status)}
              className="[&_svg]:size-7"
              onClick={send('skip_forward')}
            >
              <SkipIcon>
                <RotateCw aria-hidden />
              </SkipIcon>
            </StageIconButton>
            {player.nextEpisode?.isLocked === false && (
              // Why: out of the row, so play stays in the middle of the window; the narrowest one has no room for it.
              <StageIconButton
                label={strings.nextEpisode}
                className="absolute left-full ml-3 @max-[18rem]:hidden [&_svg]:fill-current"
                onClick={send('next')}
              >
                <SkipForward aria-hidden />
              </StageIconButton>
            )}
          </div>
          <StageProgress player={player} events={events} className="inset-x-3 bottom-3">
            {(shown) => (
              <p
                aria-hidden
                className="pointer-events-none absolute bottom-4 left-0 text-xs font-semibold text-white tabular-nums"
              >
                <StageTime shown={shown} duration={player.durationSeconds} />
              </p>
            )}
          </StageProgress>
        </div>
        {player.subtitle && (
          <div
            className={cn(
              'pointer-events-none absolute inset-x-[2cqw] transition-[bottom,opacity] duration-200',
              isPlaying ? SUBTITLE_WHILE_PLAYING : 'bottom-12 @max-[28rem]:opacity-0',
            )}
          >
            <StageSubtitle subtitle={player.subtitle} className="text-[max(1.9cqw,0.875rem)]" />
          </div>
        )}
      </div>
    </div>
  )
}
