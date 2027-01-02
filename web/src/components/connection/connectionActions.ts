import { createContext, use } from 'react'

import type { Watch } from '@/bridge/usePresenter'

/** What a failure needs from the app; ConnectionProvider gives it, and a component's own tests go without. */
export interface ConnectionActions {
  /** Opens the page that explains what is happening. */
  openTrouble(cause: string): void
  /** Calls onFixed once what failed works again. */
  observeFixed(cause: string, onFixed: () => void): Watch
  /** The Lottie file that draws the cause. */
  readAnimation(cause: string, isDark: boolean): string
  /** A screen tells the failure itself, so the notice steps aside until the returned function runs. */
  addShownFailure(): () => void
}

export const ConnectionActionsContext = createContext<ConnectionActions | null>(null)

export function useConnectionActions(): ConnectionActions | null {
  return use(ConnectionActionsContext)
}
