/*
 * Why: a dialog route (a sheet, the login warning) opens over a screen without making it lose the top screen, so a
 * screen's own shortcuts tell its keys apart by where they land and by an open dialog: Radix's dialogs don't set
 * aria-modal, so any open one counts. An open menu (a right click's) counts too: Space and the arrows move in it, and
 * letters search it.
 */
const OVERLAYS = '[role="dialog"], [role="alertdialog"], [role="menu"]'

export function isInDialog(target: EventTarget | null): boolean {
  const isInside = target instanceof Element && target.closest(OVERLAYS) !== null
  return isInside || document.querySelector(OVERLAYS) !== null
}
