import { memo, type ReactNode } from 'react'

interface WhileSeenProps {
  /** Read only by the comparison below: the children never need it. */
  isSeen: boolean
  children: ReactNode
}

/** Leaves its children as last drawn while nobody sees them, so what still changes meanwhile doesn't render them. */
export const WhileSeen = memo<WhileSeenProps>(
  function WhileSeen({ children }) {
    return children
  },
  (_, next) => !next.isSeen,
)
