import { useMessages } from '@/i18n/I18nProvider'
import { useMediaQuery } from '@/lib/useMediaQuery'
import { cn } from '@/lib/utils'
import type { BookCover } from './model'

interface Props {
  cover: BookCover
  /** The person's switch, as CoverDrawing takes it. */
  canMove: boolean
  onClick: () => void
  className?: string
}

/**
 * The whole cover as a button that plays its finale again, drawn over it. It is only there once the finale was seen, or
 * it would tell, a screen reader too, that there is one, and only where the cover moves, since it would do nothing else.
 */
export function ReplayFinaleButton({ cover, canMove, onClick, className }: Props) {
  const { cover: strings } = useMessages()
  const isMotionReduced = useMediaQuery('(prefers-reduced-motion: reduce)')
  if (!cover.isFinaleVisible || !canMove || isMotionReduced) return null
  return (
    <button
      type="button"
      aria-label={strings.replayFinale}
      className={cn(
        'absolute inset-0 cursor-pointer rounded-[inherit] outline-none focus-visible:ring-[3px] focus-visible:ring-ring focus-visible:ring-inset',
        className,
      )}
      onClick={onClick}
    />
  )
}
