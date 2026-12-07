import type { ReactNode } from 'react'

import { useHeaderHeightVariable } from '@/lib/useHeaderHeightVariable'
import { cn } from '@/lib/utils'

/**
 * The bar over a screen drawn inside the app's frame, which sticks to the top as the screen scrolls: it holds the
 * screen's breadcrumb, where the screens outside the frame have a back button and their title. isHidden slides it up
 * out of the way, for a screen that gives its content the whole screen while it scrolls.
 */
export function FrameHeader({ children, isHidden = false }: { children: ReactNode; isHidden?: boolean }) {
  const headerRef = useHeaderHeightVariable()
  return (
    <header
      ref={headerRef}
      inert={isHidden}
      className={cn(
        'sticky top-0 z-10 flex h-14 items-center gap-3 border-b bg-background/90 px-4 backdrop-blur transition-transform duration-200 md:px-6',
        isHidden && '-translate-y-full',
      )}
    >
      {children}
    </header>
  )
}
