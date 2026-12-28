import type { CSSProperties, ReactNode } from 'react'

import { DialogCloseButton } from '@/components/DialogCloseButton'
import { focusContentFirst } from '@/components/focusContentFirst'
import { RouteDialog } from '@/components/RouteDialog'
import { Button } from '@/components/ui/button'
import { DialogContent, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog'
import { useMediaQuery } from '@/lib/useMediaQuery'
import { cn } from '@/lib/utils'
import { WIDE_LAYOUT_QUERY } from '@/navigation/stackLayout'

/*
 * Why: a snackbar host in the footer shows its message right above the footer's buttons. The transform makes the footer
 * the box the snackbar is fixed in, so the overlay height it stands on is the footer's own, and what the page keeps
 * free under it (the tabs, the mini player, the rail) is behind the dialog.
 */
const footerStyle = {
  transform: 'translateZ(0)',
  '--bottom-overlay-height': '100%',
  '--reader-bar-height': '0px',
  '--bottom-bar-height': '0px',
  '--mini-player-height': '0px',
  '--rail-width': '0px',
} as CSSProperties

interface Props {
  title: string
  /** A decorative mark before the title. */
  icon?: ReactNode
  /**
   * Set for a dialog that asks for a choice (an action in its content, or not): it draws this button under the content
   * instead of the X.
   */
  cancelLabel?: string
  /** The dialog's own actions, kept in view under the content that scrolls. */
  footer?: ReactNode
  /** Fills the window of a phone, as a screen, for content that needs the height; still a dialog on a wide one. */
  isScreenOnPhone?: boolean
  /** Asks the ViewModel to close the sheet; the X or Cancel, Escape and a click outside all send it. */
  onDismiss: () => void
  /** Classes for the dialog's box, such as a wider maximum width. */
  className?: string
  children: ReactNode
}

/*
 * Why: the web's take on the other UIs' sheets (the theme, the app language, contact support): a dialog with its title
 * and an X over the content, as shadcn/ui's dialogs close. It stays open until its ViewModel pops the route from the
 * shared back stack, so closing it only sends the dismiss event. The content scrolls when it is taller than the window,
 * with the title and the way out kept in view.
 */
export function SheetDialog({
  title,
  icon,
  cancelLabel,
  footer,
  isScreenOnPhone = false,
  onDismiss,
  className,
  children,
}: Props) {
  const isWide = useMediaQuery(WIDE_LAYOUT_QUERY)
  const isScreen = isScreenOnPhone && !isWide
  return (
    <RouteDialog onDismiss={onDismiss}>
      {/*
       * Why: centered with margins instead of the dialog's translate, which would make it the box a fixed descendant
       * (the study suggestion's snackbar) is placed in, so that one stays at the window's bottom instead of scrolling.
       */}
      <DialogContent
        aria-describedby={undefined}
        onOpenAutoFocus={focusContentFirst}
        className={cn(
          'inset-0 m-auto h-fit max-h-[85svh] translate-none gap-0 overflow-y-auto p-0',
          className,
          // Why: after the caller's classes, whose widths are the dialog's.
          isScreen && 'flex h-dvh max-h-none w-full max-w-none flex-col rounded-none border-0 sm:max-w-none',
        )}
      >
        <DialogHeader className="sticky top-0 z-10 flex-row items-center gap-3 bg-background pt-4 pr-4 pb-2 pl-6 text-left">
          {icon}
          <DialogTitle className="min-w-0 flex-1">{title}</DialogTitle>
          {cancelLabel === undefined && <DialogCloseButton onClick={onDismiss} />}
        </DialogHeader>
        <div
          className={cn(
            'flex flex-col gap-6 px-6 pt-1',
            cancelLabel === undefined ? 'pb-6' : 'pb-2',
            isScreen && 'flex-1',
          )}
        >
          {children}
        </div>
        {footer !== undefined && (
          <div className="sticky bottom-0 z-10 border-t bg-background px-6 py-3" style={footerStyle}>
            {footer}
          </div>
        )}
        {cancelLabel !== undefined && (
          <DialogFooter className="sticky bottom-0 z-10 bg-background px-6 pt-3 pb-6">
            <Button variant="outline" onClick={onDismiss}>
              {cancelLabel}
            </Button>
          </DialogFooter>
        )}
      </DialogContent>
    </RouteDialog>
  )
}
