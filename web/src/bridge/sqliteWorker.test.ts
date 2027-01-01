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

/** With the default OPFS VFS of a cross-origin isolated page too, which keeps a database of its own. */
function fakeSqlite() {
  // Why: the worker calls these with new, as it does the VFSs' database constructors.
  const PoolDb = function () {
    opened.push('pool')
  }
  const OtherDb = function () {
    opened.push('other')
  }
  return {
    oo1: { OpfsDb: OtherDb },
    installOpfsSAHPoolVfs: () => {
      if (!isPoolHeld) return Promise.resolve({ OpfsSAHPoolDb: PoolDb })
      installsWhileHeld++
      return Promise.reject(new DOMException('held', 'NoModificationAllowedError'))
    },
  }
}

/** Another page has the Web Lock until the returned function runs. */
function stubLockHeldByAnotherPage(): () => void {
  let grant = () => {}
  const locks = {
    request: (_name: string, callback: () => void) =>
      new Promise(() => {
        grant = callback
      }),
  }
  vi.stubGlobal('navigator', { storage: navigator.storage, locks })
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

  it('waits for another page to let go of the database, and never opens a second one', async () => {
    sqliteInit.mockResolvedValue(fakeSqlite())
    await startWorkerAndOpenDatabase()
    await vi.advanceTimersByTimeAsync(60_000)
    expect(replies).toEqual([])
    expect(opened).toEqual([])

    isPoolHeld = false
    await vi.advanceTimersByTimeAsync(100)

    expect(replies).toEqual([{ id: 1, data: { databaseId: 0 } }])
    expect(opened).toEqual(['pool'])
    expect(installsWhileHeld).toBe(0)
  })

  it('opens the database as soon as the page holding its lock is gone', async () => {
    const releaseLock = stubLockHeldByAnotherPage()
    sqliteInit.mockResolvedValue(fakeSqlite())
    await startWorkerAndOpenDatabase()
    await vi.advanceTimersByTimeAsync(60_000)
    expect(replies).toEqual([])

    isPoolHeld = false
    releaseLock()
    await vi.advanceTimersByTimeAsync(0)

    expect(opened).toEqual(['pool'])
  })

  it('answers with an error, and lets go of the lock, when the database cannot be set up', async () => {
    let isLockReleased = false
    const locks = {
      request: async (_name: string, callback: () => Promise<void>) => {
        await callback()
        isLockReleased = true
      },
    }
    vi.stubGlobal('navigator', { storage: navigator.storage, locks })
    isPoolHeld = false
    sqliteInit.mockResolvedValue({
      ...fakeSqlite(),
      installOpfsSAHPoolVfs: () => Promise.reject(new Error('no OPFS')),
    })
    await startWorkerAndOpenDatabase()

    await vi.advanceTimersByTimeAsync(0)

    expect(replies).toEqual([{ id: 1, error: 'the database could not be set up in this browser' }])
    expect(opened).toEqual([])
    expect(isLockReleased).toBe(true)
  })
})
