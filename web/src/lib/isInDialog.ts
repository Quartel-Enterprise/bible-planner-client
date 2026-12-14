/*
 * Why: a dialog route (a sheet, the login warning) opens over a screen without making it lose the top screen, so a
 * screen's own shortcuts tell its keys apart by where they land and by an open dialog: Radix's dialogs don't set
 * aria-modal, so any open one counts.
 */
export function isInDialog(target: EventTarget | null): boolean {
  const isInside = target instanceof Element && target.closest('[role="dialog"], [role="alertdialog"]') !== null
  return isInside || document.querySelector('[role="dialog"], [role="alertdialog"]') !== null
}
