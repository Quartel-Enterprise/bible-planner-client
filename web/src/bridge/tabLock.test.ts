import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { ownTab } from './tabLock'

interface Request {
  readonly options: LockOptions
  readonly grant: () => void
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
    vi.stubGlobal('navigator', {
      locks: {
        request: (_name: string, options: LockOptions, callback: () => Promise<void>) =>
          new Promise((resolve, reject) => {
            const request: Request = {
              options,
              isReleased: false,
              grant: () => {
                void callback().then(() => {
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
    lastRequest().fail(new DOMException('timed out', 'TimeoutError'))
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
