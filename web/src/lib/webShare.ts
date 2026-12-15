/** Whether the browser has the Web Share API at all; without it a screen offers no share button. */
export function canWebShare(): boolean {
  return typeof navigator.share === 'function'
}

/*
 * Why: Safari only lets a share through while the click that asked for it is still running, so the check happens
 * synchronously in that click. A browser without canShare is trusted to take the data.
 */
export function canShareData(data: ShareData): boolean {
  if (!canWebShare()) return false
  return typeof navigator.canShare !== 'function' || navigator.canShare(data)
}

/*
 * Why: closing the share sheet (AbortError) and a click while it is still open (InvalidStateError) reject, which leaves
 * things as they are and is no error.
 */
export function isShareDismissal(error: unknown): boolean {
  return error instanceof DOMException && (error.name === 'AbortError' || error.name === 'InvalidStateError')
}

/** Opens the browser's share sheet, resolving to how it ended; a refusal is logged under what was shared. */
export async function webShare(data: ShareData, what: string): Promise<'shared' | 'cancelled' | 'failed'> {
  try {
    await navigator.share(data)
    return 'shared'
  } catch (error: unknown) {
    if (isShareDismissal(error)) return 'cancelled'
    console.error(`Sharing ${what} failed`, error)
    return 'failed'
  }
}
