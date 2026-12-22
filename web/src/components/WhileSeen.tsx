import { memo, type ReactNode } from 'react'

/** Leaves its children as last drawn while nobody sees them, so what still changes meanwhile doesn't render them. */
export const WhileSeen = memo(
  function WhileSeen({ children }: { isSeen: boolean; children: ReactNode }) {
    return children
  },
  (_, next) => !next.isSeen,
)
