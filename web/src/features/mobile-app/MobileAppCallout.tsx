import { Smartphone, X } from 'lucide-react'

import { useMessages } from '@/i18n/I18nProvider'

interface Props {
  /** Opens the dialog with the code and the stores. */
  onClick: () => void
  /** Hides the callout for good; the Profile tab keeps a row that opens the same dialog. */
  onDismiss: () => void
}

/*
 * Why: the app's frame invites a computer's user to get the phone app from the end of the sidebar, the one place every
 * screen shows without taking room from its content. Two buttons side by side rather than one inside the other, so each
 * has its own name and focus.
 */
export function MobileAppCallout({ onClick, onDismiss }: Props) {
  const { mobileApp: strings } = useMessages()
  return (
    <div className="flex items-center rounded-lg border bg-background">
      <button
        type="button"
        onClick={onClick}
        className="flex min-w-0 flex-1 items-center gap-2.5 rounded-s-lg py-2.5 ps-3 text-start outline-none hover:bg-muted/60 focus-visible:ring-[3px] focus-visible:ring-ring/50"
      >
        <Smartphone aria-hidden className="size-[18px] shrink-0 text-muted-foreground" />
        <span className="flex min-w-0 flex-col">
          <span className="line-clamp-2 text-sm leading-tight font-medium">{strings.calloutTitle}</span>
          <span className="truncate text-xs text-muted-foreground">{strings.calloutSubtitle}</span>
        </span>
      </button>
      <button
        type="button"
        aria-label={strings.calloutDismiss}
        title={strings.calloutDismiss}
        onClick={onDismiss}
        className="flex size-9 shrink-0 items-center justify-center rounded-e-lg text-muted-foreground outline-none hover:text-foreground focus-visible:ring-[3px] focus-visible:ring-ring/50"
      >
        <X aria-hidden className="size-4" />
      </button>
    </div>
  )
}
