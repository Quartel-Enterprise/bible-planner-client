import { act, renderHook } from '@testing-library/react'
import { describe, expect, it } from 'vitest'

import type { AddressLink, LinkStorage } from './link'
import { useEpisodeLink } from './useEpisodeLink'

class FakeStorage implements LinkStorage {
  readonly removed: string[] = []

  getItem(): string | null {
    return null
  }

  setItem() {
    // The hook only clears.
  }

  removeItem(key: string) {
    this.removed.push(key)
  }
}

interface Route {
  id: string
  kind: string
}

const main: Route = { id: '1', kind: 'main' }
const paywall: Route = { id: '2', kind: 'paywall' }
const player: Route = { id: '3', kind: 'episode_player' }
const otherPlayer: Route = { id: '4', kind: 'episode_player' }
const genesis1: AddressLink = {
  kind: 'link',
  link: { book: 'genesis', number: 1, startSeconds: 30, language: null },
}
const publicGenesis1 = 'https://www.bibleplanner.app/e/genesis/1?t=30'

function renderLink(addressLink: AddressLink, stack: Route[], isPhone = true) {
  const storage = new FakeStorage()
  const view = renderHook(
    ({ routes, shownId }: { routes: Route[]; shownId: string | undefined }) =>
      useEpisodeLink(addressLink, routes, shownId, isPhone, storage),
    { initialProps: { routes: stack, shownId: stack.at(-1)?.id } },
  )
  const show = (routes: Route[]) => {
    view.rerender({ routes, shownId: routes.at(-1)?.id })
  }
  return { ...view, storage, show }
}

describe('useEpisodeLink', () => {
  it('shows nothing without a link', () => {
    const { result } = renderLink(null, [main])

    expect(result.current.isShown).toBe(false)
    expect(result.current.bannerHref).toBeNull()
  })

  it('shows the link over the main screen alone, with the banner on a phone', () => {
    const { result } = renderLink(genesis1, [main])

    expect(result.current.isShown).toBe(true)
    expect(result.current.bannerHref).toBe(publicGenesis1)
  })

  it('has no banner wider than a phone', () => {
    const { result } = renderLink(genesis1, [main], false)

    expect(result.current.isShown).toBe(true)
    expect(result.current.bannerHref).toBeNull()
  })

  it('waits under the paywall it opened and shows again once it closes', () => {
    const { result, show } = renderLink(genesis1, [main])

    show([main, paywall])
    expect(result.current.isShown).toBe(false)
    show([main])

    expect(result.current.isShown).toBe(true)
  })

  it('ends once it opened its player, and keeps the banner over that player until it leaves', () => {
    const { result, storage, show } = renderLink(genesis1, [main])

    act(() => {
      result.current.onOpened()
    })
    show([main, player])
    expect(result.current.link).toBeNull()
    expect(result.current.bannerHref).toBe(publicGenesis1)
    expect(storage.removed).toEqual(['bibleplanner.episodeLink'])
    show([main])
    expect(result.current.bannerHref).toBeNull()
    show([main, otherPlayer])

    expect(result.current.bannerHref).toBeNull()
  })

  it('waits under a player it did not open, and shows again once that player leaves', () => {
    const { result, storage, show } = renderLink(genesis1, [main])

    show([main, otherPlayer])
    expect(result.current.isShown).toBe(false)
    expect(result.current.bannerHref).toBeNull()
    show([main])

    expect(result.current.isShown).toBe(true)
    expect(result.current.link).toEqual(genesis1)
    expect(storage.removed).toEqual([])
  })

  it('hides the banner over a screen pushed over its player', () => {
    const { result, show } = renderLink(genesis1, [main])

    act(() => {
      result.current.onOpened()
    })
    show([main, player])
    show([main, player, paywall])

    expect(result.current.bannerHref).toBeNull()
  })

  it('goes with its banner when the person leaves it', () => {
    const { result, storage, show } = renderLink(genesis1, [main])

    act(() => {
      result.current.onDismiss()
    })
    show([main, otherPlayer])

    expect(result.current.isShown).toBe(false)
    expect(result.current.bannerHref).toBeNull()
    expect(storage.removed).toContain('bibleplanner.episodeLink')
  })

  it('drops the banner but keeps showing a link that can not open', () => {
    const { result } = renderLink(genesis1, [main])

    act(() => {
      result.current.onUnavailable()
    })

    expect(result.current.isShown).toBe(true)
    expect(result.current.bannerHref).toBeNull()
  })

  it('shows an invalid address without a banner', () => {
    const { result } = renderLink({ kind: 'invalid' }, [main])

    expect(result.current.isShown).toBe(true)
    expect(result.current.bannerHref).toBeNull()
  })
})
