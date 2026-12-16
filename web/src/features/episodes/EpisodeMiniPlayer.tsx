import { LoaderCircle, Pause, Play, RotateCcw, RotateCw, X } from 'lucide-react'

import { useMessages } from '@/i18n/I18nProvider'
import type { EpisodeMiniPlayerMessages } from '@/i18n/messages'
import { useMediaQuery } from '@/lib/useMediaQuery'
import { cn } from '@/lib/utils'
import { SceneImage } from './EpisodeStagePicture'
import { MINI_VIDEO_BOTTOM_GAP, MINI_VIDEO_MARGIN } from './miniVideo'
import type { EpisodeMiniPlayer as EpisodeMiniPlayerModel, EpisodeMiniPlayerEventKey } from './model'
import { sceneKey } from './playerFormat'

interface Props {
  player: EpisodeMiniPlayerModel
  onEvent: (key: EpisodeMiniPlayerEventKey) => void
  className?: string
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

const controlClass =
  'pointer-events-auto flex size-10 items-center justify-center rounded-full text-white outline-none hover:bg-white/15 focus-visible:ring-[3px] focus-visible:ring-white/60 [&_svg]:size-5'

/*
 * Why: the episode's mini player is the stage itself, playing in a small card at the end of the window as YouTube's
 * does (miniVideo.ts sizes it): play or pause and stop over the video, a thin line for the progress, and a click
 * anywhere else opens the player. Only the card takes clicks, so the page beside it stays usable. A loading episode
 * shows a spinner where its play button goes.
 */
export function EpisodeMiniPlayer({ player, onEvent, className }: Props) {
  const { episodeMiniPlayer: strings } = useMessages()
  const isMotionReduced = useMediaQuery('(prefers-reduced-motion: reduce)')
  const send = (key: EpisodeMiniPlayerEventKey) => () => {
    onEvent(key)
  }
  return (
    <div
      className={cn('pointer-events-none flex justify-end', className)}
      style={{ paddingInline: MINI_VIDEO_MARGIN, paddingBottom: MINI_VIDEO_BOTTOM_GAP }}
    >
      <div
        role="region"
        aria-label={strings.nowPlaying}
        className="pointer-events-auto relative aspect-video w-[min(100%,clamp(184px,calc(50%+12px),320px))] overflow-hidden rounded-xl bg-[#0c0e16] font-sans shadow-lg"
      >
        <button
          type="button"
          aria-label={`${strings.openPlayer}, ${player.title}`}
          className="absolute inset-0 outline-none focus-visible:ring-[3px] focus-visible:ring-white/60 focus-visible:ring-inset"
          onClick={send('open')}
        >
          {player.scenes.map((scene) => (
            <SceneImage key={sceneKey(scene)} scene={scene} isMotionReduced={isMotionReduced} />
          ))}
          <span className="absolute inset-0 bg-[radial-gradient(ellipse_at_center,transparent_55%,rgb(0_0_0/0.55)_100%)]" />
          <span className="absolute inset-0 bg-gradient-to-b from-black/50 to-transparent to-60%" />
        </button>
        <div className="pointer-events-none absolute inset-x-0 top-0 flex items-center justify-between">
          {player.status === 'loading' ? (
            <span aria-hidden className="flex size-10 items-center justify-center text-white">
              <LoaderCircle className="size-5 animate-spin" />
            </span>
          ) : (
            <button
              type="button"
              aria-label={playLabelOf(player.status, strings)}
              className={controlClass}
              onClick={send('play_pause')}
            >
              <PlayIcon status={player.status} />
            </button>
          )}
          <button type="button" aria-label={strings.stop} className={controlClass} onClick={send('close')}>
            <X aria-hidden />
          </button>
        </div>
        {player.progress != null && (
          <span
            role="progressbar"
            aria-label={strings.position}
            aria-valuemin={0}
            aria-valuemax={100}
            aria-valuenow={Math.round(player.progress * 100)}
            className="pointer-events-none absolute inset-x-0 bottom-0 h-[3px] bg-white/30"
          >
            <span className="block h-full bg-primary" style={{ width: `${String(player.progress * 100)}%` }} />
          </span>
        )}
      </div>
    </div>
  )
}
