/** Whether the browser can open its share sheet; without it the share popover offers Copy alone. */
export function canShareLink(): boolean {
  return typeof navigator.share === 'function'
}

/*
 * Why: the native apps hand the link to the system share sheet with the episode's title; the web does the same through
 * the Web Share API. Closing the share sheet (AbortError) and a click while it is still open (InvalidStateError)
 * reject, which is no error.
 */
export async function shareLink(title: string, url: string): Promise<void> {
  try {
    await navigator.share({ title, url })
  } catch (error: unknown) {
    if (error instanceof DOMException && (error.name === 'AbortError' || error.name === 'InvalidStateError')) return
    console.error('Sharing the episode link failed', error)
  }
}
