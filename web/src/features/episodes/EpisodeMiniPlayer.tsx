import { ChevronLeft, ChevronRight, LoaderCircle, Pause, Play, RotateCcw, RotateCw, VolumeX, X } from 'lucide-react'
import { useEffect, useMemo, useRef, useState, type CSSProperties } from 'react'

import { useMessages } from '@/i18n/I18nProvider'
import type { EpisodeMiniPlayerMessages } from '@/i18n/messages'
import { useMediaQuery } from '@/lib/useMediaQuery'
import { cn } from '@/lib/utils'
import { SceneImage } from './EpisodeStagePicture'
import { getEpisodeVolume, saveEpisodeVolume, useEpisodeVolume, withMuteToggled } from './episodeVolume'
import { dockedRectsIn, MINI_VIDEO_GAP, miniVideoArea, miniVideoRectIn, rememberMiniVideoCorner } from './miniVideo'
import type {
  EpisodeMiniPlayerDrag,
  EpisodeMiniPlayer as EpisodeMiniPlayerModel,
  EpisodeMiniPlayerEventKey,
  EpisodeMiniPlayerPlacement,
} from './model'
import { sceneKey } from './playerFormat'
import { useMiniVideoDrag, type MiniVideoOffset } from './useMiniVideoDrag'

interface Props {
  player: EpisodeMiniPlayerModel
  placement: EpisodeMiniPlayerPlacement
  onEvent: (key: EpisodeMiniPlayerEventKey) => void
  onDragEnd: (drag: EpisodeMiniPlayerDrag) => void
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

// Why: an episode muted on the watch page plays on muted here, which says so and brings the sound back.
function UnmuteButton({ onUnmute }: { onUnmute: () => void }) {
  const { episodePlayer: strings } = useMessages()
  const { isMuted } = useEpisodeVolume()
  if (!isMuted) return null
  return (
    <button
      type="button"
      aria-label={strings.unmute}
      title={strings.unmute}
      className={controlClass}
      onClick={() => {
        saveEpisodeVolume(withMuteToggled(getEpisodeVolume()))
        onUnmute()
      }}
    >
      <VolumeX aria-hidden />
    </button>
  )
}

// Why: a drag let go keeps the video where it was dropped until its new place comes back from the ViewModel.
const SETTLE_FALLBACK_MS = 150

// Why: the room the video may use is a fixed layer beside the rail and above the bottom navigation; it follows resizes.
function useMiniVideoArea(layer: HTMLElement | null): DOMRect {
  const [area, setArea] = useState(() => miniVideoArea())
  useEffect(() => {
    if (!layer) return
    const update = () => {
      setArea(layer.getBoundingClientRect())
    }
    update()
    const observer = typeof ResizeObserver === 'undefined' ? null : new ResizeObserver(update)
    observer?.observe(layer)
    window.addEventListener('resize', update)
    return () => {
      observer?.disconnect()
      window.removeEventListener('resize', update)
    }
  }, [layer])
  return area
}

function translate(x: number, y: number, offset: MiniVideoOffset | null): string {
  return `translate(${String(x + (offset?.x ?? 0))}px, ${String(y + (offset?.y ?? 0))}px)`
}

/*
 * Why: the episode's mini player is the stage itself, playing in a small card as YouTube's does (miniVideo.ts places
 * it): play or pause and stop over the video, a thin line for the progress, and a click anywhere else opens the
 * player. Dragged with the mouse or a finger, it settles in the corner it was heading to; flung past a side it docks
 * there as a small tab that brings it back. Only the card and the tab take clicks, so the page around stays usable. In a
 * bottom corner it keeps its height in the slot, which the pages keep clear of. A loading episode shows a spinner where
 * its play button goes.
 */
export function EpisodeMiniPlayer({ player, placement, onEvent, onDragEnd }: Props) {
  const { episodeMiniPlayer: strings } = useMessages()
  const isMotionReduced = useMediaQuery('(prefers-reduced-motion: reduce)')
  const [layer, setLayer] = useState<HTMLDivElement | null>(null)
  const area = useMiniVideoArea(layer)
  // Why: read once per layer, not on each of the ten renders a second the progress brings; every language is LTR today.
  const isRightToLeft = useMemo(() => (layer ? getComputedStyle(layer).direction === 'rtl' : false), [layer])
  const placementKey = `${placement.corner}:${String(placement.isDocked)}`
  // Why: a drag let go stays where it was dropped only until its new place comes back; then the video springs into it.
  const [dropped, setDropped] = useState<{ offset: MiniVideoOffset; isTab: boolean; key: string } | null>(null)
  const kept = dropped?.key === placementKey ? dropped : null
  const settleTimer = useRef<number | undefined>(undefined)
  const docked = placement.isDocked ? dockedRectsIn(area, placement, isRightToLeft) : null
  const video = docked?.video ?? miniVideoRectIn(area, placement.corner, isRightToLeft)

  useEffect(() => {
    rememberMiniVideoCorner(placement.corner)
  }, [placement.corner])
  useEffect(
    () => () => {
      window.clearTimeout(settleTimer.current)
    },
    [],
  )

  const release = (center: { x: number; y: number }, offset: MiniVideoOffset, isTab: boolean) => {
    setDropped({ offset, isTab, key: placementKey })
    onDragEnd({
      centerX: center.x + offset.x,
      centerY: center.y + offset.y,
      velocityX: offset.velocityX,
      velocityY: offset.velocityY,
      areaWidth: area.width,
      areaHeight: area.height,
      videoWidth: video.width,
      isRightToLeft,
    })
    window.clearTimeout(settleTimer.current)
    settleTimer.current = window.setTimeout(() => {
      setDropped(null)
    }, SETTLE_FALLBACK_MS)
  }
  const videoDrag = useMiniVideoDrag((offset) => {
    release(
      { x: video.x - area.left + video.width / 2, y: video.y - area.top + video.height / 2 },
      offset,
      false,
    )
  })
  // Why: the tab stands for the video centered on its side's edge, half of it out of the room.
  const tabDrag = useMiniVideoDrag((offset) => {
    release(
      { x: docked?.isOnLeft ? 0 : area.width, y: video.y - area.top + video.height / 2 },
      offset,
      true,
    )
  })
  const videoOffset = videoDrag.offset ?? (kept && !kept.isTab ? kept.offset : null)
  const tabOffset = tabDrag.offset ?? (kept?.isTab ? kept.offset : null)
  const settle = (offset: MiniVideoOffset | null): CSSProperties['transition'] =>
    offset || isMotionReduced ? 'none' : 'transform 350ms cubic-bezier(0.2, 0, 0, 1)'
  const coversBottom = !placement.isDocked && placement.corner.startsWith('bottom')
  const send = (key: EpisodeMiniPlayerEventKey) => () => {
    onEvent(key)
  }

  return (
    <>
      {coversBottom && <div aria-hidden style={{ height: video.height + MINI_VIDEO_GAP }} />}
      <div
        ref={setLayer}
        className="pointer-events-none fixed top-0 right-0 bottom-[var(--bottom-bar-height,0px)] left-[var(--rail-width,0px)] overflow-hidden"
      >
        <div
          role="region"
          aria-label={strings.nowPlaying}
          // Why: docked, the video waits out of sight, so its buttons take no focus and no screen reader reads them.
          inert={placement.isDocked}
          aria-hidden={placement.isDocked}
          {...videoDrag.handlers}
          className="pointer-events-auto absolute top-0 left-0 aspect-video touch-none overflow-hidden rounded-xl bg-[#0c0e16] font-sans shadow-lg select-none"
          style={{
            width: video.width,
            transform: translate(video.x - area.left, video.y - area.top, videoOffset),
            transition: settle(videoOffset),
          }}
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
            <div className="flex">
              <UnmuteButton onUnmute={send('unmute')} />
              <button type="button" aria-label={strings.stop} className={controlClass} onClick={send('close')}>
                <X aria-hidden />
              </button>
            </div>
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
        {docked && (
          <button
            type="button"
            aria-label={strings.show}
            {...tabDrag.handlers}
            onClick={send('undock')}
            className={cn(
              'pointer-events-auto absolute top-0 left-0 flex touch-none items-center justify-center bg-[#0c0e16] text-white shadow-lg outline-none select-none focus-visible:ring-[3px] focus-visible:ring-white/60 [&_svg]:size-5',
              docked.isOnLeft ? 'rounded-r-xl' : 'rounded-l-xl',
            )}
            style={{
              width: docked.tab.width,
              height: docked.tab.height,
              transform: translate(docked.tab.x - area.left, docked.tab.y - area.top, tabOffset),
              transition: settle(tabOffset),
            }}
          >
            {docked.isOnLeft ? <ChevronRight aria-hidden /> : <ChevronLeft aria-hidden />}
          </button>
        )}
      </div>
    </>
  )
}

