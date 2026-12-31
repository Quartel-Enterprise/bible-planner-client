import { SkeletonBlock } from '@/components/SkeletonBlock'
import { cn } from '@/lib/utils'

/**
 * A placeholder bar for text that is still loading: a skeleton block the size of a line of text, which may sit where
 * the text does. className gives it another size or shape.
 */
export function SkeletonText({ className }: { className?: string }) {
  return <SkeletonBlock as="span" className={cn('block h-3.5 rounded', className)} />
}
