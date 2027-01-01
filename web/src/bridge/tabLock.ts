/*
 * One tab at a time runs the app: its database (the SQLite worker of :core:provider:room) can only be held by one
 * page. A Web Lock says which tab that is, another tab asks before it takes it over, and the one that loses it is told.
 */

const TAB_LOCK_NAME = 'bibleplanner-tab'

/*
 * Why: the page this one replaced (a reload, the one that left for the sign-in provider) may still be letting go of the
 * lock, so a held one isn't taken for another tab right away.
 */
const OWNER_WAIT_MS = 2000

/**
 * Resolves once this tab may start the app. While another one holds it, [showTaken] is called with the way to take it
 * over. [onLost] is called if another tab takes it over later.
 */
export async function ownTab(showTaken: (takeOver: () => void) => void, onLost: () => void): Promise<void> {
  let isHeld = await requestTab({ signal: AbortSignal.timeout(OWNER_WAIT_MS) }, onLost)
  // Why: a take-over that didn't get the lock leaves this tab without it, so taking over is offered again.
  while (!isHeld) {
    isHeld = await new Promise<boolean>((resolve) => {
      showTaken(() => {
        void requestTab({ steal: true }, onLost).then(resolve)
      })
    })
  }
}

/** Resolves true with the lock held, false if another tab kept it until the request gave up. */
function requestTab(options: LockOptions, onLost: () => void): Promise<boolean> {
  // Why: without Web Locks (a page that isn't a secure context) the worker still waits for the database.
  if (!('locks' in navigator)) return Promise.resolve(true)
  return new Promise((resolve) => {
    let isHeld = false
    navigator.locks
      .request(TAB_LOCK_NAME, options, () => {
        isHeld = true
        resolve(true)
        return new Promise<void>((release) => {
          // Why: the next page of this tab must not find the lock held by the one it replaces, and a page the browser
          // keeps for back/forward would hold it. Such a page starts over when shown again, to ask for it again.
          addEventListener('pagehide', () => {
            release()
          })
          addEventListener('pageshow', (event) => {
            if (event.persisted) window.location.reload()
          })
        })
      })
      .catch((error: unknown) => {
        if (isHeld) onLost()
        // Why: any other failure isn't another tab, and taking over would fail the same way, so the app starts.
        else resolve(!(error instanceof DOMException && ['AbortError', 'TimeoutError'].includes(error.name)))
      })
  })
}
