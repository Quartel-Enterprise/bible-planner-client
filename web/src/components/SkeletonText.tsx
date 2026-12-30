import { cn } from '@/lib/utils'

/** A placeholder bar for text that is still loading, hidden from screen readers. */
export function SkeletonText({ className }: { className?: string }) {
  return <span aria-hidden className={cn('block h-3.5 animate-pulse rounded bg-muted', className)} />
}
