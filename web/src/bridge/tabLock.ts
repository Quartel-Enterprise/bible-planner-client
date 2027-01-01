/*
 * One tab at a time runs the app: its database (the SQLite worker of :core:provider:room) can only be held by one
 * page. A Web Lock says which tab that is, another tab asks before it takes it over, and the one that loses it is told.
 */

const TAB_LOCK_NAME = 'bibleplanner-tab'

/*
 * Why: the page this one replaced (a reload, the one that left for the sign-in provider) may still be letting go of the
 * lock, so the tab that last ran the app waits for it. Any other tab doesn't: a request it left waiting would be given
 * the lock when the tab in use reloads.
 */
const OWNER_WAIT_MS = 2000

/** In sessionStorage, which stays with a tab through its reloads, while the tab is the one running the app. */
const OWNER_KEY = 'bibleplanner-tab-owner'

/** The lock the SQLite worker of :core:provider:room holds while it has the database (its POOL_NAME). */
const DATABASE_LOCK_NAME = 'bibleplanner-sahpool'
const DATABASE_WAIT_MS = 5000

/**
 * Resolves once this tab may start the app. While another one holds it, [showTaken] is called with the way to take it
 * over. [onLost] is called if another tab takes it over later.
 */
export async function ownTab(showTaken: (takeOver: () => void) => void, onLost: () => void): Promise<void> {
  const firstRequest = wasOwner() ? { signal: AbortSignal.timeout(OWNER_WAIT_MS) } : { ifAvailable: true }
  let isHeld = await requestTab(firstRequest, onLost)
  // Why: a take-over that didn't get the lock leaves this tab without it, so taking over is offered again.
  while (!isHeld) {
    isHeld = await new Promise<boolean>((resolve) => {
      showTaken(() => {
        void requestTab({ steal: true }, onLost).then(resolve)
      })
    })
  }
}

/**
 * Resolves once no other page has the database, which this tab owning the app doesn't guarantee: a page of a version
 * without the tab's lock, or one the browser suspended before it could reload, keeps it. [showHeld] is called when that
 * takes a while, since only closing that page ends the wait.
 */
export async function waitForDatabase(showHeld: () => void): Promise<void> {
  if (!('locks' in navigator)) return
  const timer = setTimeout(showHeld, DATABASE_WAIT_MS)
  try {
    await navigator.locks.request(DATABASE_LOCK_NAME, () => undefined)
  } catch {
    // Why: the worker asks for the lock again and reports what keeps the database from opening.
  } finally {
    clearTimeout(timer)
  }
}

function wasOwner(): boolean {
  try {
    return window.sessionStorage.getItem(OWNER_KEY) !== null
  } catch {
    return false
  }
}

function rememberOwner(isOwner: boolean) {
  try {
    if (isOwner) window.sessionStorage.setItem(OWNER_KEY, 'true')
    else window.sessionStorage.removeItem(OWNER_KEY)
  } catch {
    // Why: a browser that blocks storage only loses the wait for the replaced page; the button still takes over.
  }
}

/** Resolves true with the lock held, false if another tab has it. */
function requestTab(options: LockOptions, onLost: () => void): Promise<boolean> {
  // Why: without Web Locks (a page that isn't a secure context) the worker still waits for the database.
  if (!('locks' in navigator)) return Promise.resolve(true)
  return new Promise((resolve) => {
    let isHeld = false
    navigator.locks
      .request(TAB_LOCK_NAME, options, (lock) => {
        // Why: ifAvailable answers a held lock with null.
        if (lock === null) {
          resolve(false)
          return undefined
        }
        isHeld = true
        rememberOwner(true)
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
        if (isHeld) {
          rememberOwner(false)
          onLost()
        }
        // Why: any other failure isn't another tab, and taking over would fail the same way, so the app starts.
        else resolve(!(error instanceof DOMException && ['AbortError', 'TimeoutError'].includes(error.name)))
      })
  })
}
