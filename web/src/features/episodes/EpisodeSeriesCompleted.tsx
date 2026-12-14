import { Trophy } from 'lucide-react'
import { useState } from 'react'

import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from '@/components/ui/alert-dialog'
import { useMessages } from '@/i18n/I18nProvider'
import { cn } from '@/lib/utils'

/**
 * "Series complete" with a trophy, on a series' header, its row of the Episodes tab and a book's series card once
 * every published episode was heard to the end. Its text is what a screen reader hears.
 */
export function EpisodeSeriesCompletedBadge({ className }: { className?: string }) {
  const { episodes: strings } = useMessages()
  return (
    <span
      className={cn(
        'inline-flex w-fit items-center gap-1.5 rounded-full bg-primary/12 px-2 py-1 text-xs font-semibold text-primary',
        className,
      )}
    >
      <Trophy aria-hidden className="size-3.5" />
      {strings.seriesCompleted}
    </span>
  )
}

interface CelebrationProps {
  bookName: string
  /** The episode count to celebrate, or null when there is none to show. */
  episodeCount: number | null | undefined
  /** Called once the person closes it, which is when the celebration is saved. */
  onDismiss: (episodeCount: number) => void
}

/**
 * The series' achievement, shown once when every published episode was heard to the end. Why: the count closed here
 * stays closed until the saved one catches up, so the dialog doesn't linger or report it twice meanwhile.
 */
export function EpisodeSeriesCompletedDialog({ bookName, episodeCount, onDismiss }: CelebrationProps) {
  const { episodes: strings } = useMessages()
  const [dismissedCount, setDismissedCount] = useState<number | null>(null)
  const shownCount = episodeCount != null && episodeCount !== dismissedCount ? episodeCount : null
  const dismiss = () => {
    if (shownCount == null) return
    setDismissedCount(shownCount)
    onDismiss(shownCount)
  }
  return (
    <AlertDialog
      open={shownCount != null}
      onOpenChange={(isOpen) => {
        if (!isOpen) dismiss()
      }}
    >
      <AlertDialogContent>
        <AlertDialogHeader className="items-center text-center sm:items-center sm:text-center">
          <Trophy aria-hidden className="size-8 text-primary" />
          <AlertDialogTitle>{strings.seriesCompletedTitle(bookName)}</AlertDialogTitle>
          <AlertDialogDescription>{strings.seriesCompletedMessage(shownCount ?? episodeCount ?? 0)}</AlertDialogDescription>
        </AlertDialogHeader>
        <AlertDialogFooter>
          <AlertDialogAction onClick={dismiss}>{strings.seriesCompletedOk}</AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  )
}
