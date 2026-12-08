import { Lock, MonitorPlay } from 'lucide-react'

import { CheckDot } from '@/components/CheckDot'
import { clamp } from '@/lib/clamp'
import { cn } from '@/lib/utils'

/*
 * Why: episodes have no pictures of their own in the lists (fetching each one's grant would cost a request per row),
 * so every tile is drawn in the app's own colors, 16:9 with rounded corners, as on the other UIs.
 */
const artClassName =
  'relative flex aspect-video shrink-0 items-center justify-center overflow-hidden rounded-xl bg-linear-to-br from-primary/25 to-primary/5'

/** A series' tile: the art with a video icon. Decorative: the row beside it names the series. */
export function EpisodeSeriesTile({ className }: { className?: string }) {
  return (
    <span aria-hidden className={cn(artClassName, className)}>
      <MonitorPlay className="size-6 text-primary" />
    </span>
  )
}

interface EpisodeTileProps {
  episodeNumber: number
  progressPercent: number
  isFinished: boolean
  isLocked: boolean
  className?: string
}

/**
 * An episode's tile: its number on a seal, a lock over a dimmed art for a Pro one or a check for one listened, and a
 * bar of how much was heard. Decorative: the row beside it says the number and whether it is Pro, listened or playing.
 */
export function EpisodeTile({ episodeNumber, progressPercent, isFinished, isLocked, className }: EpisodeTileProps) {
  const percent = clamp(progressPercent, 0, 100)
  return (
    <span aria-hidden className={cn(artClassName, className)}>
      <span className="flex size-8 items-center justify-center rounded-full bg-background text-sm font-bold text-foreground tabular-nums">
        {episodeNumber}
      </span>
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
