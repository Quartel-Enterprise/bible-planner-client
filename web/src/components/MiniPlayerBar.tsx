import { X } from 'lucide-react'
import type { ReactNode } from 'react'

import { Button } from '@/components/ui/button'
import { cn } from '@/lib/utils'

interface Props {
  /** What the region is announced as ("Now playing"). */
  label: string
  progressLabel: string
  /** null keeps the line out (an episode that can't load). */
  progress: number | null | undefined
  title: string
  subtitle: string
  openLabel: string
  onOpen: () => void
  closeLabel: string
  onClose: () => void
  /** Drawn before the title, inside the button that opens the player (the episode's picture). */
  leading?: ReactNode
  actions: ReactNode
  className?: string
}

/** A mini player's round side control: a ghost icon button beside the filled play button. */
export function MiniPlayerSideButton({
  label,
  onClick,
  children,
}: {
  label: string
  onClick: () => void
  children: ReactNode
}) {
  return (
    <Button variant="ghost" size="icon" aria-label={label} className="size-9 shrink-0 rounded-full" onClick={onClick}>
      {children}
    </Button>
  )
}

/*
 * Why: the chapter's and the episode's mini players are the same bar, as the v2 design draws the episodes' one: the
 * progress as a thin line on its top, what plays and where it stands, a tap there opening the player, the controls
 * beside it and a way to stop.
 */
export function MiniPlayerBar({
  label,
  progressLabel,
  progress,
  title,
  subtitle,
  openLabel,
  onOpen,
  closeLabel,
  onClose,
  leading,
  actions,
  className,
}: Props) {
  return (
    <div
      role="region"
      aria-label={label}
      className={cn(
        'relative flex h-16 items-center gap-3 overflow-hidden border-t bg-background pr-3 pl-4 font-sans',
        className,
      )}
    >
      {progress != null && (
        <span
          role="progressbar"
          aria-label={progressLabel}
          aria-valuemin={0}
          aria-valuemax={100}
          aria-valuenow={Math.round(progress * 100)}
          className="absolute inset-x-0 top-0 h-0.5 bg-muted"
        >
          <span className="block h-full bg-primary" style={{ width: `${String(progress * 100)}%` }} />
        </span>
      )}
      <button
        type="button"
        aria-label={`${openLabel}, ${title}`}
        className="flex min-w-0 flex-1 items-center gap-3 rounded-md text-left outline-none focus-visible:ring-[3px] focus-visible:ring-ring/50"
        onClick={onOpen}
      >
        {leading}
        <span className="flex min-w-0 flex-col">
          <span className="truncate text-sm leading-[18px] font-semibold">{title}</span>
          <span className="truncate text-xs leading-4 text-muted-foreground">{subtitle}</span>
        </span>
      </button>
      <span className="flex shrink-0 items-center gap-1">{actions}</span>
      <Button
        variant="ghost"
        size="icon"
        aria-label={closeLabel}
        className="size-8 shrink-0 rounded-full text-muted-foreground"
        onClick={onClose}
      >
        <X aria-hidden />
      </Button>
    </div>
  )
}
