import { afterEach, describe, expect, it, vi } from 'vitest'

import type { AddressHistory } from '@/lib/addressHistory'
import {
  clearPendingLink,
  parseAddress,
  publicUrl,
  readPendingLink,
  sessionLinkStorage,
  takeAddressLink,
  type LinkStorage,
} from './link'

class FakeStorage implements LinkStorage {
  readonly values = new Map<string, string>()

  getItem(key: string): string | null {
    return this.values.get(key) ?? null
  }

  setItem(key: string, value: string) {
    this.values.set(key, value)
  }

  removeItem(key: string) {
    this.values.delete(key)
  }
}

class FakeHistory implements AddressHistory {
  readonly state = { biblePlannerDepth: 0 }
  readonly replaced: { state: unknown; url: string }[] = []

  replaceState(state: unknown, _unused: string, url: string) {
    this.replaced.push({ state, url })
  }
}

const NOW = 1_800_000_000_000
const genesis1 = { book: 'genesis', number: 1, startSeconds: null, language: null }

describe('parseAddress', () => {
  it('reads the book, the number and the optional start and language', () => {
    expect(parseAddress('/e/genesis/1', '')).toEqual({ kind: 'link', link: genesis1 })
    expect(parseAddress('/e/1-samuel/12/', '?t=492&lang=pt-BR')).toEqual({
      kind: 'link',
      link: { book: '1-samuel', number: 12, startSeconds: 492, language: 'pt-BR' },
    })
    expect(parseAddress('/e/genesis/0', '?lang=es')).toEqual({
      kind: 'link',
      link: { book: 'genesis', number: 0, startSeconds: null, language: 'es' },
    })
  })

  it('drops a start or language it can not use, keeping the episode', () => {
    for (const search of ['?t=-3', '?t=12.5', '?t=abc', '?t=999999', '?lang=fr', '?lang=PT-br', '?t=&lang=']) {
      expect(parseAddress('/e/genesis/1', search)).toEqual({ kind: 'link', link: genesis1 })
    }
  })

  it('takes an address under /e/ whose book or number can not be one as invalid', () => {
    for (const path of [
      '/e/',
      '/e/genesis',
      '/e/genesis/',
      '/e/genesis/01',
      '/e/genesis/-1',
      '/e/genesis/1.5',
      '/e/genesis/10000',
      '/e/Genesis/1',
      '/e/gen%20esis/1',
      '/e/genesis/1/2',
      '/e//1',
    ]) {
      expect(parseAddress(path, '')).toEqual({ kind: 'invalid' })
    }
  })

  it('finds no link outside /e/', () => {
    for (const path of ['/', '/episodes/genesis/1', '/e', '/ex/genesis/1']) {
      expect(parseAddress(path, '?t=3')).toBeNull()
    }
  })
})

describe('publicUrl', () => {
  it('builds the link the native apps open, with the start and language it came with', () => {
    expect(publicUrl(genesis1)).toBe('https://www.bibleplanner.app/e/genesis/1')
    expect(publicUrl({ book: 'genesis', number: 1, startSeconds: 492, language: 'en' })).toBe(
      'https://www.bibleplanner.app/e/genesis/1?t=492&lang=en',
    )
  })
})

describe('takeAddressLink', () => {
  it('keeps a link from the address and sends the address back to the root, hash and history state kept', () => {
    const storage = new FakeStorage()
    const history = new FakeHistory()

    const link = takeAddressLink({ pathname: '/e/genesis/1', search: '?t=30', hash: '#x' }, history, storage, NOW)

    expect(link).toEqual({ kind: 'link', link: { ...genesis1, startSeconds: 30 } })
    expect(history.replaced).toEqual([{ state: history.state, url: '/#x' }])
    expect(readPendingLink(storage, NOW + 1000)).toEqual(link)
  })

  it('keeps an invalid /e/ address too, so the app says the episode is not available', () => {
    const storage = new FakeStorage()

    const link = takeAddressLink({ pathname: '/e/genesis/x', search: '', hash: '' }, new FakeHistory(), storage, NOW)

    expect(link).toEqual({ kind: 'invalid' })
    expect(readPendingLink(storage, NOW)).toEqual({ kind: 'invalid' })
  })

  it('leaves another address as it is and returns the link a sign-in left pending', () => {
    const storage = new FakeStorage()
    takeAddressLink({ pathname: '/e/genesis/1', search: '', hash: '' }, new FakeHistory(), storage, NOW)
    const history = new FakeHistory()

    const link = takeAddressLink({ pathname: '/', search: '?code=abc', hash: '' }, history, storage, NOW + 60_000)

    expect(link).toEqual({ kind: 'link', link: genesis1 })
    expect(history.replaced).toEqual([])
  })
})

describe('readPendingLink', () => {
  it('forgets a link left for more than half an hour', () => {
    const storage = new FakeStorage()
    takeAddressLink({ pathname: '/e/genesis/1', search: '', hash: '' }, new FakeHistory(), storage, NOW)

    expect(readPendingLink(storage, NOW + 31 * 60_000)).toBeNull()
    expect(storage.values.size).toBe(0)
  })

  it('drops a value it can not read', () => {
    const storage = new FakeStorage()
    for (const value of ['{', '{"at":1}', JSON.stringify({ at: NOW, link: { kind: 'link', link: { book: 'x' } } })]) {
      storage.setItem('bibleplanner.episodeLink', value)

      expect(readPendingLink(storage, NOW)).toBeNull()
      expect(storage.values.size).toBe(0)
    }
  })

  it('has nothing once the link was cleared', () => {
    const storage = new FakeStorage()
    takeAddressLink({ pathname: '/e/genesis/1', search: '', hash: '' }, new FakeHistory(), storage, NOW)

    clearPendingLink(storage)

    expect(readPendingLink(storage, NOW)).toBeNull()
  })
})

describe('sessionLinkStorage', () => {
  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('keeps the link in the tab session', () => {
    const storage = sessionLinkStorage()

    storage.setItem('bibleplanner.test', 'x')

    expect(storage.getItem('bibleplanner.test')).toBe('x')
    storage.removeItem('bibleplanner.test')
    expect(storage.getItem('bibleplanner.test')).toBeNull()
  })

  it('keeps nothing, without throwing, where the browser blocks the storage', () => {
    vi.spyOn(window, 'sessionStorage', 'get').mockImplementation(() => {
      throw new DOMException('blocked', 'SecurityError')
    })
    const storage = sessionLinkStorage()

    storage.setItem('bibleplanner.test', 'x')

    expect(storage.getItem('bibleplanner.test')).toBeNull()
    expect(() => {
      storage.removeItem('bibleplanner.test')
    }).not.toThrow()
  })

  it('does not throw when a write or read fails', () => {
    vi.spyOn(Storage.prototype, 'setItem').mockImplementation(() => {
      throw new DOMException('full', 'QuotaExceededError')
    })
    vi.spyOn(Storage.prototype, 'getItem').mockImplementation(() => {
      throw new DOMException('blocked', 'SecurityError')
    })
    const storage = sessionLinkStorage()

    expect(() => {
      storage.setItem('bibleplanner.test', 'x')
    }).not.toThrow()
    expect(storage.getItem('bibleplanner.test')).toBeNull()
  })
})
