import { AudioLines } from 'lucide-react'
import { useLayoutEffect, useRef, useState, type ReactNode } from 'react'

import { useMessages } from '@/i18n/I18nProvider'
import { cn } from '@/lib/utils'
import type { EpisodeScene, EpisodeSubtitle } from './model'
import { sceneTransform } from './playerFormat'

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

/*
 * Why: a scene's picture, which fades in over the one before it (the timeline keeps that one on for a moment, so the two
 * cross-fade) once it has loaded, and zooms or pans slowly with the scene's progress. A picture that loaded keeps its
 * URL when the grant is renewed; one still loading or that failed tries the new URL, a remembered one included.
 */
export function SceneImage({ scene, isMotionReduced }: { scene: EpisodeScene; isMotionReduced: boolean }) {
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

/**
 * What "Audio only" shows where the scenes would be, on the stage and in the mini player: the episode's cover, dimmed,
 * and the words saying so, which className places and sizes. Spans, since the mini player draws it inside a button.
 */
export function AudioOnlyCover({ coverUrl, className }: { coverUrl: string | null | undefined; className?: string }) {
  const { episodePlayer: strings } = useMessages()
  return (
    <span className="absolute inset-0">
      {coverUrl && (
        <img src={coverUrl} alt="" draggable={false} className="absolute inset-0 size-full object-cover opacity-40" />
      )}
      <span className={cn('absolute flex items-center justify-center gap-2 font-semibold text-white', className)}>
        <AudioLines aria-hidden className="size-4 shrink-0 text-episode-stage-accent" />
        {strings.audioOnly}
      </span>
    </span>
  )
}

/** Scales its content down to fit the box when it is taller, as a grid of many rows on a small stage is. */
export function StageFit({ className, children }: { className?: string; children: ReactNode }) {
  const boxRef = useRef<HTMLDivElement>(null)
  const contentRef = useRef<HTMLDivElement>(null)
  const [scale, setScale] = useState(1)
  useLayoutEffect(() => {
    const box = boxRef.current
    const content = contentRef.current
    // Why: an observer only reports while its own window draws, and the stage also shows in a Picture-in-Picture window.
    const Observer = box?.ownerDocument.defaultView?.ResizeObserver
    if (!box || !content || !Observer) return
    const measure = () => {
      const height = content.offsetHeight
      setScale(height > box.clientHeight && height > 0 ? box.clientHeight / height : 1)
    }
    measure()
    const observer = new Observer(measure)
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

export function StageSubtitle({ subtitle, className }: { subtitle: EpisodeSubtitle; className?: string }) {
  const { episodePlayer: strings } = useMessages()
  return (
    <p
      className={cn(
        'mx-auto max-w-[90%] rounded-md bg-black/62 px-[1cqw] py-[0.4cqw] text-center text-[1.9cqw] text-white',
        className,
      )}
    >
      {subtitle.speakerName && <strong>{strings.subtitleSpeaker(subtitle.speakerName)} </strong>}
      {subtitle.text}
    </p>
  )
}

