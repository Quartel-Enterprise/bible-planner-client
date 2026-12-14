import type { ReactNode } from 'react'

import { useElementSizeVariable } from '@/lib/useElementSizeVariable'

/*
 * Why: the chapter's and the episode's mini players take turns at the bottom of every screen (their ViewModels let at
 * most one show), so one slot measures whichever draws as --mini-player-height. Each mirroring the variable itself, the
 * one leaving would remove the value the other had just set.
 */
export function RootMiniPlayerSlot({ children }: { children: ReactNode }) {
  const heightRef = useElementSizeVariable<HTMLDivElement>('--mini-player-height')
  return (
    <div
      ref={heightRef}
      className="fixed right-0 bottom-[var(--bottom-bar-height,0px)] left-[var(--rail-width,0px)] z-30"
    >
      {children}
    </div>
  )
}
