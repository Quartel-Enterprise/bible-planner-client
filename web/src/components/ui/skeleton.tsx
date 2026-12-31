import * as React from 'react'
import { Slot } from 'radix-ui'

import { cn } from '@/lib/utils'

function Skeleton({
  className,
  asChild = false,
  ...props
}: React.ComponentProps<'div'> & {
  /** Not in shadcn/ui's file, so kept when it is generated again: draws its child as the skeleton, as Badge does. */
  asChild?: boolean
}) {
  const Comp = asChild ? Slot.Root : 'div'
  return <Comp data-slot="skeleton" className={cn('animate-pulse rounded-md bg-accent', className)} {...props} />
}

export { Skeleton }
