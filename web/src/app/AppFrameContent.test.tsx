import { fireEvent, render, screen, within } from '@testing-library/react'
import { useEffect } from 'react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { AppFrameContent } from './AppFrameContent'
import type { MainTab } from './MainNavigation'
import { useMainTabs, type TabKey } from './mainTabs'

const tabs: MainTab[] = [
  { key: 'plans', profileName: null, profilePhotoUrl: null },
  { key: 'books', profileName: null, profilePhotoUrl: null },
  { key: 'profile', profileName: null, profilePhotoUrl: null },
]

/** What the main screen does with the frame's tabs: it shows the selected one and hears a switch before it happens. */
function Tab({ onBeforeSelect }: { onBeforeSelect: () => void }) {
  const { currentKey, onBeforeTabSelect } = useMainTabs()
  useEffect(() => onBeforeTabSelect(onBeforeSelect), [onBeforeTabSelect, onBeforeSelect])
  return <p>{`Tab ${currentKey}`}</p>
}

function renderFrame(shownKind: string, ownerTab?: TabKey, stackSize = 2) {
  const onPopToMain = vi.fn<() => void>()
  const onBeforeSelect = vi.fn<() => void>()
  const frame = (kind: string, owner: TabKey | undefined, size: number) => (
    <AppFrameContent
      tabs={tabs}
      settledTabKeys={tabs.map((tab) => tab.key)}
      shownKind={kind}
      stackSize={size}
      ownerTab={owner}
      onPopToMain={onPopToMain}
    >
      <Tab onBeforeSelect={onBeforeSelect} />
    </AppFrameContent>
  )
  const view = render(frame(shownKind, ownerTab, stackSize))
  return {
    onPopToMain,
    onBeforeSelect,
    rerender: (kind: string, owner?: TabKey, size = 2) => {
      view.rerender(frame(kind, owner, size))
    },
  }
}

function rail(): HTMLElement {
  const [navigation] = screen.getAllByRole('navigation', { name: 'Main navigation', hidden: true })
  if (!navigation) throw new Error('Expected the rail')
  return navigation
}

function railTab(name: string): HTMLElement {
  return within(rail()).getByRole('button', { name, hidden: true })
}

describe('AppFrameContent', () => {
  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('switches tab on the main screen, from its top, after telling the main screen', () => {
    const scrollTo = vi.spyOn(window, 'scrollTo').mockImplementation(() => undefined)
    const { onBeforeSelect, onPopToMain } = renderFrame('main')

    fireEvent.click(railTab('Books'))

    expect(screen.getByText('Tab books')).toBeTruthy()
    expect(onBeforeSelect).toHaveBeenCalledOnce()
    expect(onPopToMain).toHaveBeenCalledOnce()
    expect(scrollTo).toHaveBeenCalledWith({ top: 0 })
  })

  it('goes back to the tab a day came from when it is picked, where the tab was scrolled', () => {
    const scrollTo = vi.spyOn(window, 'scrollTo').mockImplementation(() => undefined)
    const { onPopToMain } = renderFrame('day', 'plans')

    expect(railTab('Plans').getAttribute('aria-current')).toBe('true')
    fireEvent.click(railTab('Plans'))

    expect(onPopToMain).toHaveBeenCalledOnce()
    expect(screen.getByText('Tab plans')).toBeTruthy()
    expect(scrollTo).not.toHaveBeenCalled()
  })

  it('goes back to the main screen before showing another tab picked from a day, from its top once it shows', () => {
    const scrollTo = vi.spyOn(window, 'scrollTo').mockImplementation(() => undefined)
    const { onPopToMain, rerender } = renderFrame('day', 'plans')

    fireEvent.click(railTab('Profile'))

    expect(onPopToMain).toHaveBeenCalledOnce()
    expect(screen.getByText('Tab plans')).toBeTruthy()
    expect(railTab('Plans').getAttribute('aria-current')).toBe('true')
    expect(scrollTo).not.toHaveBeenCalled()
    rerender('main')
    expect(screen.getByText('Tab profile')).toBeTruthy()
    expect(railTab('Profile').getAttribute('aria-current')).toBe('page')
    expect(scrollTo).toHaveBeenCalledExactlyOnceWith({ top: 0 })
  })

  it('drops a tab picked from a day when another screen opens instead of the main one', () => {
    const scrollTo = vi.spyOn(window, 'scrollTo').mockImplementation(() => undefined)
    const { rerender } = renderFrame('day', 'plans')
    fireEvent.click(railTab('Profile'))

    rerender('chat', 'plans')
    rerender('main')

    expect(screen.getByText('Tab plans')).toBeTruthy()
    expect(scrollTo).not.toHaveBeenCalled()
  })

  it('keeps a tab picked from a paywall over a day while going back lands on the day first', () => {
    const scrollTo = vi.spyOn(window, 'scrollTo').mockImplementation(() => undefined)
    const { rerender } = renderFrame('paywall', 'plans', 3)
    fireEvent.click(railTab('Profile'))

    rerender('day', 'plans', 2)
    expect(scrollTo).not.toHaveBeenCalled()
    rerender('main', undefined, 1)

    expect(screen.getByText('Tab profile')).toBeTruthy()
    expect(scrollTo).toHaveBeenCalledExactlyOnceWith({ top: 0 })
  })

  it('takes the Books tab with a book the back stack brings back', () => {
    vi.spyOn(window, 'scrollTo').mockImplementation(() => undefined)
    const { rerender } = renderFrame('main', 'books')
    fireEvent.click(railTab('Plans'))
    rerender('main')
    expect(screen.getByText('Tab plans')).toBeTruthy()

    rerender('main', 'books')

    expect(screen.getByText('Tab books')).toBeTruthy()
  })

  it('takes the tab of a screen the back stack brings back after another tab was picked', () => {
    vi.spyOn(window, 'scrollTo').mockImplementation(() => undefined)
    const { rerender } = renderFrame('day', 'plans')
    fireEvent.click(railTab('Books'))
    rerender('main')
    expect(screen.getByText('Tab books')).toBeTruthy()

    rerender('day', 'plans')

    expect(screen.getByText('Tab plans')).toBeTruthy()
    expect(railTab('Plans').getAttribute('aria-current')).toBe('true')
  })

  it('keeps the picked tab while the screens above the main one belong to none', () => {
    vi.spyOn(window, 'scrollTo').mockImplementation(() => undefined)
    const { rerender } = renderFrame('main')
    fireEvent.click(railTab('Profile'))

    rerender('paywall')

    expect(screen.getByText('Tab profile')).toBeTruthy()
  })

  it('frames the screens listed as framed, the reader and the chat without the phone bar, and no other screen', () => {
    const { rerender } = renderFrame('main')
    const aside = rail().closest('aside')
    const bottomBar = screen.getAllByRole('navigation', { name: 'Main navigation', hidden: true })[1]

    expect([aside?.hidden, bottomBar?.hidden]).toEqual([false, false])
    rerender('day', 'plans')
    expect([aside?.hidden, bottomBar?.hidden]).toEqual([false, false])
    rerender('read', 'plans')
    expect([aside?.hidden, bottomBar?.hidden]).toEqual([false, true])
    for (const kind of ['day_study', 'chapter_study']) {
      rerender(kind, 'plans')
      expect([aside?.hidden, bottomBar?.hidden]).toEqual([false, false])
    }
    rerender('chat', 'plans')
    expect([aside?.hidden, bottomBar?.hidden]).toEqual([false, true])
    rerender('paywall', 'profile')
    expect([aside?.hidden, bottomBar?.hidden]).toEqual([false, false])
    for (const kind of ['annotations', 'release_notes']) {
      rerender(kind, 'profile')
      expect([aside?.hidden, bottomBar?.hidden]).toEqual([false, false])
    }
    rerender('crop_photo')
    expect([aside?.hidden, bottomBar?.hidden]).toEqual([true, true])
  })

  describe('a tab the shared ViewModel stops listing', () => {
    const withEpisodes: MainTab[] = [
      { key: 'plans', profileName: null, profilePhotoUrl: null },
      { key: 'books', profileName: null, profilePhotoUrl: null },
      { key: 'episodes', profileName: null, profilePhotoUrl: null },
      { key: 'profile', profileName: null, profilePhotoUrl: null },
    ]

    function renderTabs(listed: MainTab[], ownerTab?: TabKey, isSettled = true) {
      const onPopToMain = vi.fn<() => void>()
      const frame = (current: MainTab[], owner: TabKey | undefined, settled: boolean) => (
        <AppFrameContent
          tabs={current}
          settledTabKeys={settled ? current.map((tab) => tab.key) : null}
          shownKind="main"
          stackSize={2}
          ownerTab={owner}
          onPopToMain={onPopToMain}
        >
          <Tab onBeforeSelect={vi.fn<() => void>()} />
        </AppFrameContent>
      )
      const view = render(frame(listed, ownerTab, isSettled))
      return {
        onPopToMain,
        rerender: (current: MainTab[], owner?: TabKey, settled = true) => {
          view.rerender(frame(current, owner, settled))
        },
      }
    }

    it('keeps a restored Episodes screen while the list of tabs is not settled yet', () => {
      const { onPopToMain } = renderTabs(tabs, 'episodes', false)

      expect(screen.getByText('Tab episodes')).toBeTruthy()
      expect(onPopToMain).not.toHaveBeenCalled()
    })

    it('falls back to Plans when the selected tab leaves the list', () => {
      vi.spyOn(window, 'scrollTo').mockImplementation(() => undefined)
      const { rerender, onPopToMain } = renderTabs(withEpisodes)
      fireEvent.click(railTab('Episodes'))
      expect(screen.getByText('Tab episodes')).toBeTruthy()
      onPopToMain.mockClear()

      rerender(tabs)

      expect(screen.getByText('Tab plans')).toBeTruthy()
      expect(within(rail()).queryByRole('button', { name: 'Episodes', hidden: true })).toBeNull()
      expect(onPopToMain).not.toHaveBeenCalled()
    })

    it('closes the series the tab opened along with it', () => {
      const { rerender, onPopToMain } = renderTabs(withEpisodes)
      rerender(withEpisodes, 'episodes')
      expect(screen.getByText('Tab episodes')).toBeTruthy()

      rerender(tabs, 'episodes')

      expect(screen.getByText('Tab plans')).toBeTruthy()
      expect(onPopToMain).toHaveBeenCalledOnce()
    })

    it('asks again to close the series of a tab that left the list until it closes', () => {
      vi.useFakeTimers()
      try {
        const { rerender, onPopToMain } = renderTabs(withEpisodes, 'episodes')
        rerender(tabs, 'episodes')
        expect(onPopToMain).toHaveBeenCalledOnce()

        vi.advanceTimersByTime(1000)
        expect(onPopToMain).toHaveBeenCalledTimes(2)

        rerender(tabs)
        vi.advanceTimersByTime(3000)
        expect(onPopToMain).toHaveBeenCalledTimes(2)
      } finally {
        vi.useRealTimers()
      }
    })

    it('keeps a series the back stack brings back while the tabs are not listed yet', () => {
      const { rerender, onPopToMain } = renderTabs([], undefined, false)
      rerender([], 'episodes', false)
      expect(screen.getByText('Tab episodes')).toBeTruthy()

      rerender(withEpisodes, 'episodes')

      expect(screen.getByText('Tab episodes')).toBeTruthy()
      expect(onPopToMain).not.toHaveBeenCalled()
    })
  })
})
