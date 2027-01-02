import type { SkipRun } from '@/lib/useSkipRun'
import { cn } from '@/lib/utils'

/** Keeps the bubble whole at both ends of the bar. */
const EDGE = '1.5rem'

/**
 * "-10" or "+10" over a position bar, in its thumb's place, while the keys skip, as a video site shows it. Its parent is
 * the bar, which it follows; a screen reader hears the position itself.
 */
export function SkipBubble({ run, fraction, className }: { run: SkipRun; fraction: number; className?: string }) {
  return (
    <span
      aria-hidden
      className={cn(
        'pointer-events-none absolute top-1/2 z-10 -translate-x-1/2 -translate-y-1/2 rounded-full bg-primary px-2.5 py-1 text-xs leading-none font-bold text-primary-foreground tabular-nums shadow-sm animate-in fade-in duration-150',
        className,
      )}
      style={{ left: `clamp(${EDGE}, ${String(fraction * 100)}%, calc(100% - ${EDGE}))` }}
    >
      {run.seconds > 0 ? `+${String(run.seconds)}` : String(run.seconds)}
    </span>
  )
}
