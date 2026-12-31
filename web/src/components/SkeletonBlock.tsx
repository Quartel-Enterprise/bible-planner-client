import { Skeleton } from '@/components/ui/skeleton'
import { cn } from '@/lib/utils'

/**
 * A shape standing for a part of a screen that is still loading: shadcn/ui's skeleton with the corners of the cards it
 * stands for, still when the reader asked for less motion, and hidden from screen readers. className gives its size.
 * as makes it a span, for inside a button, a label or a line of text, where a div may not go; the span is still a
 * block, so it takes the size className gives.
 */
export function SkeletonBlock({ as: Element = 'div', className }: { as?: 'div' | 'span'; className: string }) {
  return (
    <Skeleton asChild aria-hidden className={cn('block rounded-lg motion-reduce:animate-none', className)}>
      <Element />
    </Skeleton>
  )
}
