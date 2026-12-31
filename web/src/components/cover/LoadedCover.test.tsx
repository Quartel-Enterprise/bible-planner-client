import { act, fireEvent, render } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { LoadedCover } from './LoadedCover'
import { useCoverFiles } from './useCoverFiles'

vi.mock('./useCoverFiles', () => ({ useCoverFiles: vi.fn(() => null) }))

let report: IntersectionObserverCallback = () => undefined

function move(isIntersecting: boolean) {
  act(() => {
    report([{ isIntersecting, boundingClientRect: { width: 1, height: 1 } } as never], {} as never)
  })
}

function endScroll() {
  act(() => {
    vi.runAllTimers()
  })
}

function renderCover(isLoadedAtRest: boolean) {
  const { container } = render(
    <LoadedCover
      bookId="GEN"
      kind="SERIES"
      share={1}
      canMove
      isLoadedAtRest={isLoadedAtRest}
      fallback={<i data-testid="loaded" />}
    />,
  )
  return () => container.querySelector('[data-testid="loaded"]') !== null
}

describe('LoadedCover', () => {
  beforeEach(() => {
    vi.useFakeTimers()
    vi.mocked(useCoverFiles).mockClear()
    vi.stubGlobal(
      'IntersectionObserver',
      class {
        observe = vi.fn()
        disconnect = vi.fn()
        constructor(callback: IntersectionObserverCallback) {
          report = callback
        }
      },
    )
  })

  afterEach(() => {
    vi.useRealTimers()
    vi.unstubAllGlobals()
  })

  it('reads its files near the screen alone, and lets go of them when it is far', () => {
    const isLoaded = renderCover(false)
    expect(useCoverFiles).not.toHaveBeenCalled()

    move(true)
    expect(isLoaded()).toBe(true)

    move(false)
    expect(isLoaded()).toBe(false)
  })

  it('reads its files while the page scrolls', () => {
    const isLoaded = renderCover(false)
    fireEvent.scroll(document)
    move(true)

    expect(isLoaded()).toBe(true)
  })

  it('waits for the scroll to end to read its files, and to let go of them, where a picture is under it', () => {
    const isLoaded = renderCover(true)
    fireEvent.scroll(document)
    move(true)
    expect(useCoverFiles).not.toHaveBeenCalled()
    endScroll()
    expect(isLoaded()).toBe(true)

    fireEvent.scroll(document)
    move(false)
    expect(isLoaded()).toBe(true)
    endScroll()
    expect(isLoaded()).toBe(false)
  })

  it('never reads the files of a cover the scroll only passed by', () => {
    renderCover(true)
    fireEvent.scroll(document)
    move(true)
    move(false)
    endScroll()

    expect(useCoverFiles).not.toHaveBeenCalled()
  })
})
