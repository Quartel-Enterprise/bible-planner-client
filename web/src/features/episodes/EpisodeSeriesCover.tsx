import { LoadedCover } from '@/components/cover/LoadedCover'
import { useMediaQuery } from '@/lib/useMediaQuery'

/**
 * A series' cover in movement, over the picture of its tile. It draws nothing until it can move: its first frame is the
 * same drawing as the picture, so there is no other still to show.
 */
export function EpisodeSeriesCover({ bookId, isOneOfMany }: { bookId: string; isOneOfMany?: boolean }) {
  const isMotionReduced = useMediaQuery('(prefers-reduced-motion: reduce)')
  // Why: the files are only for moving, so a cover that stays still never asks for them, nor for their player.
  if (isMotionReduced) return null
  return (
    <LoadedCover
      bookId={bookId}
      kind="SERIES"
      share={1}
      canMove
      isOneOfMany={isOneOfMany}
      isLoadedAtRest={isOneOfMany}
      fallback={null}
      className="absolute inset-0 bg-transparent"
    />
  )
}
