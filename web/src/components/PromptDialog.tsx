import type { LucideIcon } from 'lucide-react'
import type { ReactNode } from 'react'

import { DialogCloseButton } from '@/components/DialogCloseButton'
import { focusContentFirst } from '@/components/focusContentFirst'
import { RouteDialog } from '@/components/RouteDialog'
import { DialogContent, DialogDescription, DialogTitle } from '@/components/ui/dialog'

interface Props {
  /** The decorative icon above the title. */
  icon: ReactNode
  title: string
  description: string
  /** Whether an X closes it, for a prompt whose actions include no way out. */
  isClosable?: boolean
  /** Asks the ViewModel to close the dialog; the X, Escape and a click outside send it. */
  onDismiss: () => void
  /** What goes under the text: the actions, stacked, after any content of the dialog's own. */
  children: ReactNode
}

/** A prompt's icon on its muted tile, in the primary color, decorative. */
export function PromptIconTile({ icon: Icon }: { icon: LucideIcon }) {
  return (
    <span aria-hidden className="flex size-12 items-center justify-center rounded-2xl bg-muted text-primary">
      <Icon className="size-[22px]" />
    </span>
  )
}

/*
 * Why: the web's take on the other UIs' short centered sheets (the paywall teaser, the purchase's congratulations, the
 * ways to donate): an icon, a title, a sentence and stacked actions, with no header. The actions are the way out, or
 * an X when none of them is.
 * Like every sheet it stays open until its ViewModel pops the route, and closes while a screen pushed over it covers
 * it.
 */
export function PromptDialog({ icon, title, description, isClosable = false, onDismiss, children }: Props) {
  return (
    <RouteDialog onDismiss={onDismiss}>
      {/* Why: one column that can shrink, so a long address truncates instead of pushing the X off a phone. */}
      <DialogContent
        className="max-h-[85svh] grid-cols-1 gap-4 overflow-y-auto p-6 sm:max-w-md"
        onOpenAutoFocus={focusContentFirst}
      >
        {isClosable && (
          // Why: stays in view while the content scrolls under it, taking no height of its own.
          <div className="sticky top-0 z-10 -mb-4 flex h-0 justify-end">
            <DialogCloseButton className="-mt-3 -mr-3 bg-background" onClick={onDismiss} />
          </div>
        )}
        <div className="flex flex-col items-center gap-2.5 text-center">
          {icon}
          <DialogTitle className="text-lg leading-7 font-semibold">{title}</DialogTitle>
          <DialogDescription className="text-sm">{description}</DialogDescription>
        </div>
        <div className="flex flex-col gap-2">{children}</div>
      </DialogContent>
    </RouteDialog>
  )
}
