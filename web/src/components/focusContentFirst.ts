const focusable = 'a[href], button, input, select, textarea, [tabindex]'

/**
 * A dialog's onOpenAutoFocus for one whose X comes first: focus opens on the first control of the content, where a
 * keyboard chooses, and stays on the X only when the content has none.
 */
export function focusContentFirst(event: Event) {
  const dialog = event.currentTarget
  if (!(dialog instanceof HTMLElement)) return
  const target = [...dialog.querySelectorAll<HTMLElement>(focusable)].find(
    (element) =>
      element.tabIndex >= 0 &&
      !element.matches(':disabled') &&
      !(element instanceof HTMLAnchorElement) &&
      !element.hasAttribute('data-dialog-close'),
  )
  if (!target) return
  event.preventDefault()
  target.focus()
}
