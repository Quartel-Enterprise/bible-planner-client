import { AudioLines, LoaderCircle, Maximize, Minimize } from 'lucide-react'
import { useEffect, useLayoutEffect, useRef, useState, type ReactNode } from 'react'

import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import { useMediaQuery } from '@/lib/useMediaQuery'
import { useIsTopScreen } from '@/navigation/screenVisibility'
import { cn } from '@/lib/utils'
import { EpisodeStageElements } from './EpisodeStageElements'
import type { EpisodePlayer, EpisodePlayerEvents, EpisodeScene, EpisodeSubtitle } from './model'
import { isShowingStatusOverlay, nextKicker, sceneTransform } from './playerFormat'

/*
 * Why: the URL each scene's picture last loaded from, by its cache key. A scene drawn again (back to the video from the
 * podcast) asks for the bytes the browser already holds, rather than the renewed grant's URL, which it would fetch anew.
 */
const loadedSceneUrls = new Map<string, string>()

// Why: enough for a few episodes' scenes, so a long session in one tab doesn't keep every picture it has shown.
const MAX_REMEMBERED_SCENES = 200

function rememberSceneUrl(cacheKey: string, url: string) {
  loadedSceneUrls.delete(cacheKey)
  loadedSceneUrls.set(cacheKey, url)
  const oldest = loadedSceneUrls.keys().next()
  if (loadedSceneUrls.size > MAX_REMEMBERED_SCENES && oldest.done !== true) loadedSceneUrls.delete(oldest.value)
}

/** A scene's identity: its picture without the grant and when it starts, so a renewed grant keeps its image. */
function sceneKey(scene: EpisodeScene): string {
  return `${scene.imageCacheKey}@${String(scene.fromSeconds)}`
}

/*
 * Why: a scene's picture, which fades in over the one before it (the timeline keeps that one on for a moment, so the two
 * cross-fade) once it has loaded, and zooms or pans slowly with the scene's progress. A picture that loaded keeps its
 * URL when the grant is renewed; one still loading or that failed tries the new URL, a remembered one included.
 */
function SceneImage({ scene, isMotionReduced }: { scene: EpisodeScene; isMotionReduced: boolean }) {
  const [source, setSource] = useState(() => loadedSceneUrls.get(scene.imageCacheKey) ?? scene.imageUrl)
  const [isLoaded, setIsLoaded] = useState(false)
  if (!isLoaded && source !== scene.imageUrl && !loadedSceneUrls.has(scene.imageCacheKey)) setSource(scene.imageUrl)
  return (
    <img
      src={source}
      alt=""
      draggable={false}
      className={cn(
        'absolute inset-0 size-full object-cover transition-[opacity,transform] ease-linear [transition-duration:600ms,100ms]',
        isLoaded ? 'opacity-100' : 'opacity-0',
      )}
      style={{ transform: isMotionReduced ? undefined : sceneTransform(scene.motion, scene.progress) }}
      onLoad={() => {
        rememberSceneUrl(scene.imageCacheKey, source)
        setIsLoaded(true)
      }}
      onError={() => {
        // Why: a remembered URL may not load again (its grant expired, the cache dropped it), so the scene's own does.
        loadedSceneUrls.delete(scene.imageCacheKey)
        if (source !== scene.imageUrl) setSource(scene.imageUrl)
      }}
    />
  )
}

/** Scales its content down to fit the box when it is taller, as a grid of many rows on a small stage is. */
function StageFit({ className, children }: { className?: string; children: ReactNode }) {
  const boxRef = useRef<HTMLDivElement>(null)
  const contentRef = useRef<HTMLDivElement>(null)
  const [scale, setScale] = useState(1)
  useLayoutEffect(() => {
    const box = boxRef.current
    const content = contentRef.current
    if (!box || !content || typeof ResizeObserver === 'undefined') return
    const measure = () => {
      const height = content.offsetHeight
      setScale(height > box.clientHeight && height > 0 ? box.clientHeight / height : 1)
    }
    measure()
    const observer = new ResizeObserver(measure)
    observer.observe(box)
    observer.observe(content)
    return () => {
      observer.disconnect()
    }
  }, [])
  return (
    <div ref={boxRef} className={cn('absolute flex items-center justify-center', className)}>
      <div ref={contentRef} className="w-full origin-center" style={{ transform: scale < 1 ? `scale(${String(scale)})` : undefined }}>
        {children}
      </div>
    </div>
  )
}

function StageSubtitle({ subtitle }: { subtitle: EpisodeSubtitle }) {
  const { episodePlayer: strings } = useMessages()
  return (
    <p className="mx-auto max-w-[90%] rounded-md bg-black/62 px-[1cqw] py-[0.4cqw] text-center text-[1.9cqw] text-white">
      {subtitle.speakerName && <strong>{strings.subtitleSpeaker(subtitle.speakerName)} </strong>}
      {subtitle.text}
    </p>
  )
}

function StageButton({ isPrimary, onClick, children }: { isPrimary: boolean; onClick: () => void; children: ReactNode }) {
  return (
    <Button
      variant={isPrimary ? 'default' : 'outline'}
      className={cn(
        'rounded-full',
        !isPrimary && 'border-white/40 bg-transparent text-white hover:bg-white/10 hover:text-white dark:bg-transparent',
      )}
      onClick={onClick}
    >
      {children}
    </Button>
  )
}

interface StatusProps {
  player: EpisodePlayer
  events: EpisodePlayerEvents
  /** Runs before a button that may open another screen (the paywall of a locked next episode). */
  onBeforeLeave?: () => void
}

/*
 * Why: a free next episode plays on after a countdown the person can cancel; a locked one offers Pro and listening
 * again instead, and the last episode of the series only offers listening again.
 */
function EndedCard({ player, events, onBeforeLeave }: StatusProps) {
  const { episodePlayer: strings } = useMessages()
  const next = player.nextEpisode
  const replay = () => {
    events.handleReplayClick()
  }
  const playNext = () => {
    // Why: only a locked next episode leaves the player (for its paywall); a free one plays on in the full screen.
    if (next?.isLocked) onBeforeLeave?.()
    events.handleNextEpisodeClick()
  }
  if (!next) {
    return (
      <>
        <h2 className="font-serif text-xl font-semibold text-white">{strings.finished}</h2>
        <StageButton isPrimary onClick={replay}>
          {strings.listenAgain}
        </StageButton>
      </>
    )
  }
  const hasCountdown = player.countdownSeconds != null
  return (
    <>
      <p aria-live="polite" className="text-xs font-semibold tracking-wide text-episode-stage-accent uppercase tabular-nums">
        {nextKicker(next, player.countdownSeconds, strings)}
      </p>
      <h2 className="font-serif text-xl font-semibold text-white">{strings.nextTitle(next.title)}</h2>
      <div className="flex flex-wrap justify-center gap-2.5">
        <StageButton isPrimary onClick={playNext}>
          {next.isLocked ? strings.seePro : strings.listenNow}
        </StageButton>
        {!next.isLocked && hasCountdown ? (
          <StageButton
            isPrimary={false}
            onClick={() => {
              events.handleCountdownCancelClick()
            }}
          >
            {strings.cancel}
          </StageButton>
        ) : (
          <StageButton isPrimary={false} onClick={replay}>
            {strings.listenAgain}
          </StageButton>
        )}
      </div>
    </>
  )
}

function StatusContent({ player, events, onBeforeLeave }: StatusProps) {
  const { episodePlayer: strings } = useMessages()
  if (player.status === 'loading') {
    return (
      <div role="status" className="flex flex-col items-center gap-2.5">
        <LoaderCircle aria-hidden className="size-8 animate-spin text-white" />
        <p className="text-sm text-episode-stage-muted">{strings.loading}</p>
      </div>
    )
  }
  if (player.status === 'failed') {
    const isOffline = player.failure === 'no_connection'
    return (
      <div role="alert" className="flex flex-col items-center gap-2.5">
        <h2 className="font-serif text-xl font-semibold text-white">
          {isOffline ? strings.offlineTitle : strings.failedTitle}
        </h2>
        <p className="text-sm text-episode-stage-muted">{isOffline ? strings.offlineBody : strings.failedBody}</p>
        <StageButton
          isPrimary
          onClick={() => {
            events.handleRetryClick()
          }}
        >
          {strings.retry}
        </StageButton>
      </div>
    )
  }
  if (player.status === 'ended') return <EndedCard player={player} events={events} onBeforeLeave={onBeforeLeave} />
  return null
}

/** Loading before the first frame, a failure and the end of the episode, as a card over the stage or in its place. */
export function EpisodeStatusCard({
  player,
  events,
  onBeforeLeave,
  className,
}: StatusProps & { className?: string }) {
  return (
    <div className={cn('flex flex-col items-center justify-center gap-2.5 p-5 text-center', className)}>
      <StatusContent player={player} events={events} onBeforeLeave={onBeforeLeave} />
    </div>
  )
}

function exitFullScreen() {
  if (document.fullscreenElement) document.exitFullscreen().catch(() => undefined)
}

/** The browser's full screen for the stage, where the browser allows it. */
function useFullScreen() {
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

/**
 * The 16:9 stage of an episode: its scenes with their slow zoom or pan, the elements the timeline shows over them, who
 * speaks, the subtitle, and the card that covers it while it loads, after a failure and at the end. It letterboxes in
 * the window's height, and the browser's full screen shows it alone.
 */
export function EpisodePlayerStage({ player, events }: { player: EpisodePlayer; events: EpisodePlayerEvents }) {
  const { episodePlayer: strings } = useMessages()
  const isMotionReduced = useMediaQuery('(prefers-reduced-motion: reduce)')
  const { ref: stageRef, isFullScreen, isSupported: isFullScreenSupported, toggle: toggleFullScreen } = useFullScreen()
  const elements = player.frame?.elements ?? []
  const isCovered = isShowingStatusOverlay(player)
  return (
    <div
      ref={stageRef}
      className={cn(isFullScreen ? 'flex items-center justify-center bg-black' : 'mx-auto w-full max-w-[calc(65svh*16/9)]')}
    >
      <div
        className={cn(
          '@container relative aspect-video w-full overflow-hidden bg-episode-stage',
          isFullScreen ? 'max-w-[calc(100vh*16/9)]' : 'rounded-2xl',
        )}
      >
        <div aria-hidden className="absolute inset-0 overflow-hidden">
          {player.frame?.scenes.map((scene) => (
            <SceneImage key={sceneKey(scene)} scene={scene} isMotionReduced={isMotionReduced} />
          ))}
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
        {player.speakerName && (
          <p className="absolute top-[1.6cqw] left-[1.6cqw] flex items-center gap-1.5 rounded-full bg-black/45 px-2.5 py-1 text-xs font-medium text-white">
            <AudioLines aria-hidden className="size-3.5 text-episode-stage-accent" />
            {strings.speaking(player.speakerName)}
          </p>
        )}
        {player.subtitle && (
          <div className="absolute inset-x-[2cqw] bottom-[2cqw]">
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
        {isFullScreenSupported && (
          <Button
            variant="ghost"
            size="icon"
            aria-label={isFullScreen ? strings.exitFullScreen : strings.fullScreen}
            className="absolute top-2 right-2 rounded-full bg-black/45 text-white hover:bg-black/60 hover:text-white"
            onClick={(event) => {
              // Why: a clicked button keeps the focus, and Space on it would leave the full screen, not play or pause.
              if (event.detail > 0) event.currentTarget.blur()
              toggleFullScreen()
            }}
          >
            {isFullScreen ? <Minimize aria-hidden /> : <Maximize aria-hidden />}
          </Button>
        )}
      </div>
    </div>
  )
}
