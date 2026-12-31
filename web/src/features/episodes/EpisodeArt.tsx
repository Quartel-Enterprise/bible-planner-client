import { Lock, MonitorPlay } from 'lucide-react'
import { useState, type ReactNode } from 'react'

import { CheckDot } from '@/components/CheckDot'
import { SkeletonBlock } from '@/components/SkeletonBlock'
import { clamp } from '@/lib/clamp'
import { cn } from '@/lib/utils'

// Why: the tile's own colors, 16:9 with rounded corners as on the other UIs, under the episode's thumbnail.
const artClassName = 'relative flex aspect-video shrink-0 items-center justify-center overflow-hidden rounded-xl'
// Why: the tile's own wash only where there is no picture, so the loading skeleton never shows it.
const artWashClassName = 'bg-linear-to-br from-primary/25 to-primary/5'

/**
 * The episode's thumbnail, with a pulsing skeleton over the tile while it loads; tells when there is no picture to show
 * (none, or it failed), so only then does the tile draw its own art. Public and immutable, so the browser caches it.
 */
function useArtImage(imageUrl: string | null | undefined) {
  const [loadedUrl, setLoadedUrl] = useState<string | null>(null)
  const [failedUrl, setFailedUrl] = useState<string | null>(null)
  const isShown = imageUrl != null && loadedUrl === imageUrl
  const isAbsent = imageUrl == null || failedUrl === imageUrl
  // Why: keyed by the URL, so a new one mounts a fresh image whose load or failure is its own, not the last one's.
  const image =
    imageUrl == null ? null : (
      <>
        <img
          key={imageUrl}
          src={imageUrl}
          alt=""
          loading="lazy"
          decoding="async"
          className={cn('absolute inset-0 size-full object-cover', !isShown && 'invisible')}
          onLoad={() => {
            setLoadedUrl(imageUrl)
          }}
          onError={() => {
            setFailedUrl(imageUrl)
          }}
        />
        {!isShown && !isAbsent && <SkeletonBlock className="absolute inset-0 size-full rounded-none" />}
      </>
    )
  return { image, isAbsent }
}

/** Draws a series' cover in movement, filling the tile; nothing while it can't move. */
export type RenderSeriesCover = (bookId: string) => ReactNode

interface EpisodeSeriesTileProps {
  imageUrl?: string | null
  /**
   * What moves over the picture, if anything. A series without imageUrl has no cover, so it isn't drawn. Where the picture
   * fails to load, offline say, it still is: it covers the whole tile, and the device may have it.
   */
  movingCover?: ReactNode
  className?: string
}

/**
 * A series' tile: its cover, or the art with a video icon. Decorative: the row beside it names the series. The picture
 * stays under the moving cover, so it shows until that one can be drawn, and whenever it can't.
 */
export function EpisodeSeriesTile({ imageUrl, movingCover, className }: EpisodeSeriesTileProps) {
  const { image, isAbsent } = useArtImage(imageUrl)
  return (
    <span aria-hidden className={cn(artClassName, isAbsent && artWashClassName, className)}>
      {image}
      {isAbsent && <MonitorPlay className="size-6 text-primary" />}
      {imageUrl != null && movingCover}
    </span>
  )
}

interface EpisodeTileProps {
  episodeNumber: number
  progressPercent: number
  isFinished: boolean
  isLocked: boolean
  imageUrl?: string | null
  className?: string
}

/**
 * An episode's tile: its number on a seal, a lock over a dimmed art for a Pro one or a check for one listened, and a
 * bar of how much was heard. Decorative: the row beside it says the number and whether it is Pro, listened or playing.
 */
export function EpisodeTile({
  episodeNumber,
  progressPercent,
  isFinished,
  isLocked,
  imageUrl,
  className,
}: EpisodeTileProps) {
  const percent = clamp(progressPercent, 0, 100)
  const { image, isAbsent } = useArtImage(imageUrl)
  return (
    <span aria-hidden className={cn(artClassName, isAbsent && artWashClassName, className)}>
      {image}
      {/* Why: the row beside it says the episode's number, so the seal only fills a tile with no picture. */}
      {isAbsent && (
        <span className="flex size-8 items-center justify-center rounded-full bg-background text-sm font-bold text-foreground tabular-nums">
          {episodeNumber}
        </span>
      )}
      {/* Why: both marks share a corner, so a locked episode shows its lock even if it was heard before. */}
      {isLocked ? (
        <>
          <span className="absolute inset-0 bg-black/45" />
          <Lock className="absolute top-1.5 right-1.5 size-4 text-white" />
        </>
      ) : (
        isFinished && <CheckDot className="absolute top-1.5 right-1.5 size-5" />
      )}
      {!isFinished && percent > 0 && (
        <span className="absolute inset-x-0 bottom-0 h-[3px] bg-primary/25">
          <span className="block h-full bg-primary" style={{ width: `${String(percent)}%` }} />
        </span>
      )}
    </span>
  )
}
