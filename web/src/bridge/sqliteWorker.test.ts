import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

/*
 * The SQLite worker of :core:provider:room, loaded with a fake SQLite and a fake OPFS: what it does when the page it
 * replaced (the one that left for the sign-in provider) still holds the database.
 */

const sqliteInit = vi.hoisted(() => vi.fn())

vi.mock('@sqlite.org/sqlite-wasm', () => ({ default: sqliteInit }))

interface Reply {
  readonly id: number
  readonly data?: unknown
  readonly error?: string
}

let isPoolHeld: boolean
let replies: Reply[]
let opened: string[]
let installsWhileHeld: number

function fakeDirectory() {
  const file = {
    kind: 'file',
    createSyncAccessHandle: () =>
      isPoolHeld
        ? Promise.reject(new DOMException('held', 'NoModificationAllowedError'))
        : Promise.resolve({ close: () => undefined }),
  }
  const directory = {
    getDirectoryHandle: () => Promise.resolve(directory),
    async *[Symbol.asyncIterator]() {
      yield await Promise.resolve(['database', file] as const)
    },
  }
  return directory
}

function fakeSqlite({ hasFallbackVfs }: { hasFallbackVfs: boolean }) {
  // Why: the worker calls these with new, as it does the VFSs' database constructors.
  const PoolDb = function () {
    opened.push('pool')
  }
  const FallbackDb = function () {
    opened.push('fallback')
  }
  return {
    oo1: hasFallbackVfs ? { OpfsDb: FallbackDb } : {},
    installOpfsSAHPoolVfs: () => {
      if (!isPoolHeld) return Promise.resolve({ OpfsSAHPoolDb: PoolDb })
      installsWhileHeld++
      return Promise.reject(new DOMException('held', 'NoModificationAllowedError'))
    },
  }
}

/** Another page has the Web Lock until the returned function runs; a request with a signal gives up when it aborts. */
function stubLockHeldByAnotherPage(): () => void {
  let grant = () => {}
  const locks = {
    request: (_name: string, { signal }: { signal?: AbortSignal }, callback: () => void) =>
      new Promise((_resolve, reject) => {
        grant = callback
        signal?.addEventListener('abort', () => {
          reject(signal.reason as Error)
        })
      }),
  }
  vi.stubGlobal('navigator', { storage: navigator.storage, locks })
  // Why: the fake timers don't drive AbortSignal.timeout.
  vi.spyOn(AbortSignal, 'timeout').mockImplementation((milliseconds) => {
    const controller = new AbortController()
    setTimeout(() => {
      controller.abort(new DOMException('signal timed out', 'TimeoutError'))
    }, milliseconds)
    return controller.signal
  })
  return () => {
    grant()
  }
}

async function startWorkerAndOpenDatabase() {
  // @ts-expect-error: the worker is plain JavaScript outside web/, with no declarations.
  await import('../../../core/provider/room/web-worker/worker.js')
  const send = globalThis.onmessage as unknown as (event: unknown) => void
  send({ data: { id: 1, data: { cmd: 'open', fileName: 'bibleplanner.db' } } })
}

describe('SQLite worker', () => {
  beforeEach(() => {
    vi.useFakeTimers()
    vi.resetModules()
    isPoolHeld = true
    replies = []
    opened = []
    installsWhileHeld = 0
    vi.spyOn(console, 'warn').mockImplementation(() => undefined)
    vi.stubGlobal('onmessage', null)
    vi.stubGlobal('postMessage', (reply: Reply) => replies.push(reply))
    vi.stubGlobal('navigator', { storage: { getDirectory: () => Promise.resolve(fakeDirectory()) } })
  })

  afterEach(() => {
    vi.useRealTimers()
    vi.unstubAllGlobals()
    vi.restoreAllMocks()
  })

  it('waits for the page it replaced to let go of the database, with no fallback to open', async () => {
    sqliteInit.mockResolvedValue(fakeSqlite({ hasFallbackVfs: false }))
    await startWorkerAndOpenDatabase()
    await vi.advanceTimersByTimeAsync(60_000)
    expect(replies).toEqual([])

    isPoolHeld = false
    await vi.advanceTimersByTimeAsync(100)

    expect(replies).toEqual([{ id: 1, data: { databaseId: 0 } }])
    expect(opened).toEqual(['pool'])
    expect(installsWhileHeld).toBe(0)
  })

  it('opens the same database once the replaced page is gone, rather than the fallback one', async () => {
    sqliteInit.mockResolvedValue(fakeSqlite({ hasFallbackVfs: true }))
    await startWorkerAndOpenDatabase()
    await vi.advanceTimersByTimeAsync(500)

    isPoolHeld = false
    await vi.advanceTimersByTimeAsync(100)

    expect(opened).toEqual(['pool'])
    expect(installsWhileHeld).toBe(0)
  })

  it('falls back when another tab keeps the database, without ever trying to install over it', async () => {
    sqliteInit.mockResolvedValue(fakeSqlite({ hasFallbackVfs: true }))
    await startWorkerAndOpenDatabase()

    await vi.advanceTimersByTimeAsync(5_000)

    expect(opened).toEqual(['fallback'])
    expect(installsWhileHeld).toBe(0)
  })

  it('opens the database as soon as the page holding its lock is gone', async () => {
    const releaseLock = stubLockHeldByAnotherPage()
    sqliteInit.mockResolvedValue(fakeSqlite({ hasFallbackVfs: false }))
    await startWorkerAndOpenDatabase()
    await vi.advanceTimersByTimeAsync(60_000)
    expect(replies).toEqual([])

    isPoolHeld = false
    releaseLock()
    await vi.advanceTimersByTimeAsync(0)

    expect(opened).toEqual(['pool'])
  })

  it('lets go of the lock when it falls back, so the next page can still take the database', async () => {
    let isLockReleased = false
    const locks = {
      request: async (_name: string, _options: unknown, callback: () => Promise<void>) => {
        await callback()
        isLockReleased = true
      },
    }
    vi.stubGlobal('navigator', { storage: navigator.storage, locks })
    sqliteInit.mockResolvedValue(fakeSqlite({ hasFallbackVfs: true }))
    await startWorkerAndOpenDatabase()

    await vi.advanceTimersByTimeAsync(5_000)

    expect(opened).toEqual(['fallback'])
    expect(isLockReleased).toBe(true)
  })

  it('falls back when another tab keeps the lock', async () => {
    stubLockHeldByAnotherPage()
    sqliteInit.mockResolvedValue(fakeSqlite({ hasFallbackVfs: true }))
    await startWorkerAndOpenDatabase()

    await vi.advanceTimersByTimeAsync(3_000)

    expect(opened).toEqual(['fallback'])
    expect(installsWhileHeld).toBe(0)
  })
})
