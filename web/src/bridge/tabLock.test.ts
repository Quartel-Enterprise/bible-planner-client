import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { ownTab, waitForDatabase } from './tabLock'

interface Request {
  readonly options: LockOptions
  readonly grant: () => void
  /** What ifAvailable does with a held lock. */
  readonly refuse: () => void
  readonly fail: (error: unknown) => void
  isReleased: boolean
}

let requests: Request[]

function lastRequest(): Request {
  const request = requests.at(-1)
  if (!request) throw new Error('no lock was asked for')
  return request
}

const settle = () => new Promise((resolve) => setTimeout(resolve, 0))

function start() {
  const state: { isStarted: boolean; takeOver: (() => void) | null } = { isStarted: false, takeOver: null }
  const onLost = vi.fn()
  void ownTab((takeOver) => {
    state.takeOver = takeOver
  }, onLost).then(() => {
    state.isStarted = true
  })
  return { state, onLost }
}

describe('ownTab', () => {
  beforeEach(() => {
    requests = []
    window.sessionStorage.clear()
    vi.stubGlobal('navigator', {
      locks: {
        request: (_name: string, options: LockOptions, callback: (lock: object | null) => Promise<void> | undefined) =>
          new Promise((resolve, reject) => {
            const request: Request = {
              options,
              isReleased: false,
              refuse: () => {
                void callback(null)
              },
              grant: () => {
                void Promise.resolve(callback({})).then(() => {
                  request.isReleased = true
                  resolve(undefined)
                })
              },
              fail: reject,
            }
            requests.push(request)
          }),
      },
    })
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('starts this tab when no other one runs the app', async () => {
    const { state } = start()

    lastRequest().grant()
    await settle()

    expect(state).toEqual({ isStarted: true, takeOver: null })
  })

  it('offers to take over from the tab that keeps the app, and starts once it did', async () => {
    const { state } = start()
    lastRequest().refuse()
    await settle()
    expect(state.isStarted).toBe(false)

    state.takeOver?.()
    expect(lastRequest().options).toEqual({ steal: true })
    lastRequest().grant()
    await settle()

    expect(state.isStarted).toBe(true)
  })

  it('tells the tab another one takes the app over from', async () => {
    const { onLost } = start()
    lastRequest().grant()
    await settle()
    expect(onLost).not.toHaveBeenCalled()

    lastRequest().fail(new DOMException('stolen', 'AbortError'))
    await settle()

    expect(onLost).toHaveBeenCalledOnce()
  })

  it('lets go when the page is left, so the next page of this tab finds the app free', async () => {
    const { onLost } = start()
    lastRequest().grant()
    await settle()

    window.dispatchEvent(new Event('pagehide'))
    await settle()

    expect(lastRequest().isReleased).toBe(true)
    expect(onLost).not.toHaveBeenCalled()
  })

  it('does not leave a request waiting from a new tab, which a reload of the tab in use would answer', () => {
    start()

    expect(lastRequest().options).toEqual({ ifAvailable: true })
  })

  it('waits for the page it replaced in the tab that ran the app, and not once another tab took it over', async () => {
    start()
    const owner = lastRequest()
    owner.grant()
    await settle()

    start()
    expect(lastRequest().options.signal).toBeInstanceOf(AbortSignal)

    owner.fail(new DOMException('stolen', 'AbortError'))
    await settle()
    start()

    expect(lastRequest().options).toEqual({ ifAvailable: true })
  })

  it('starts over a page the browser kept for back/forward, which let go of the app', async () => {
    const reload = vi.fn()
    vi.stubGlobal('location', { reload })
    start()
    lastRequest().grant()
    await settle()

    window.dispatchEvent(new PageTransitionEvent('pageshow', { persisted: false }))
    expect(reload).not.toHaveBeenCalled()
    window.dispatchEvent(new PageTransitionEvent('pageshow', { persisted: true }))

    expect(reload).toHaveBeenCalled()
  })

  it('starts the app when the lock fails for another reason than another tab', async () => {
    const { state } = start()

    lastRequest().fail(new DOMException('not allowed', 'SecurityError'))
    await settle()

    expect(state).toEqual({ isStarted: true, takeOver: null })
  })

  it('starts the app in a browser without Web Locks', async () => {
    vi.stubGlobal('navigator', {})

    const { state } = start()
    await settle()

    expect(state).toEqual({ isStarted: true, takeOver: null })
  })
})

describe('waitForDatabase', () => {
  let release: () => void
  let isFree: boolean

  beforeEach(() => {
    vi.useFakeTimers()
    vi.stubGlobal('navigator', {
      locks: {
        request: (_name: string, callback: () => void) =>
          new Promise<void>((resolve) => {
            release = () => {
              callback()
              resolve()
            }
          }),
      },
    })
    isFree = false
  })

  afterEach(() => {
    vi.useRealTimers()
    vi.unstubAllGlobals()
  })

  it('says nothing when the database is let go of in time', async () => {
    const showHeld = vi.fn()
    void waitForDatabase(showHeld).then(() => {
      isFree = true
    })

    release()
    await vi.advanceTimersByTimeAsync(60_000)

    expect(isFree).toBe(true)
    expect(showHeld).not.toHaveBeenCalled()
  })

  it('says another page keeps the database, and goes on once it lets go', async () => {
    const showHeld = vi.fn()
    void waitForDatabase(showHeld).then(() => {
      isFree = true
    })

    await vi.advanceTimersByTimeAsync(5_000)
    expect(showHeld).toHaveBeenCalledOnce()
    expect(isFree).toBe(false)

    release()
    await vi.advanceTimersByTimeAsync(0)

    expect(isFree).toBe(true)
  })
})
