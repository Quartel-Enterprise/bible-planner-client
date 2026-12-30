import { describe, expect, it } from 'vitest'

import type { AddressHistory } from '@/features/episode-link/link'
import { takeTestAccount } from './testAccount'

class FakeHistory implements AddressHistory {
  readonly state = { biblePlannerDepth: 0 }
  readonly replaced: { state: unknown; url: string }[] = []

  replaceState(state: unknown, _unused: string, url: string) {
    this.replaced.push({ state, url })
  }
}

describe('takeTestAccount', () => {
  it('takes the account and leaves the rest of the address', () => {
    const history = new FakeHistory()

    const account = takeTestAccount({ pathname: '/e/genesis/1', search: '?t=30&test_account=pro', hash: '#top' }, history)

    expect(account).toBe('pro')
    expect(history.replaced).toEqual([{ state: history.state, url: '/e/genesis/1?t=30#top' }])
  })

  it('leaves no question mark when the account was the only parameter', () => {
    const history = new FakeHistory()

    expect(takeTestAccount({ pathname: '/', search: '?test_account=free', hash: '' }, history)).toBe('free')
    expect(history.replaced.map((entry) => entry.url)).toEqual(['/'])
  })

  it('leaves an address that names no account alone', () => {
    const history = new FakeHistory()

    expect(takeTestAccount({ pathname: '/', search: '?t=30', hash: '' }, history)).toBeNull()
    expect(history.replaced).toEqual([])
  })
})
