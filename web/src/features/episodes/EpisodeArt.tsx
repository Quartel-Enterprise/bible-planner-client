import { Lock, MonitorPlay } from 'lucide-react'
import { useState } from 'react'

import { CheckDot } from '@/components/CheckDot'
import { clamp } from '@/lib/clamp'
import { cn } from '@/lib/utils'

// Why: the tile's own colors, 16:9 with rounded corners as on the other UIs, under the episode's thumbnail.
const artClassName =
  'relative flex aspect-video shrink-0 items-center justify-center overflow-hidden rounded-xl bg-linear-to-br from-primary/25 to-primary/5'

/**
 * The episode's thumbnail over the tile while it loads, or in its place once it has; tells when it shows, so the tile
 * draws what the picture doesn't already carry. Public and immutable, so the browser caches it by its URL.
 */
function useArtImage(imageUrl: string | null | undefined) {
  const [loadedUrl, setLoadedUrl] = useState<string | null>(null)
  const isShown = imageUrl != null && loadedUrl === imageUrl
  // Why: keyed by the URL, so a new one mounts a fresh image whose load or failure is its own, not the last one's.
  const image =
    imageUrl == null ? null : (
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
          setLoadedUrl(null)
        }}
      />
    )
  return { image, isShown }
}

/** A series' tile: its cover, or the art with a video icon. Decorative: the row beside it names the series. */
export function EpisodeSeriesTile({ imageUrl, className }: { imageUrl?: string | null; className?: string }) {
  const { image, isShown } = useArtImage(imageUrl)
  return (
    <span aria-hidden className={cn(artClassName, className)}>
      {image}
      {!isShown && <MonitorPlay className="size-6 text-primary" />}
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
  const { image, isShown } = useArtImage(imageUrl)
  return (
    <span aria-hidden className={cn(artClassName, className)}>
      {image}
      {/* Why: the thumbnail already shows the episode's number, so the seal stands in only without it. */}
      {!isShown && (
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
