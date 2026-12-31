import { act, renderHook } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { useIsNearScreen } from './useIsNearScreen'

let report: IntersectionObserverCallback
const observe = vi.fn()
const disconnect = vi.fn()
const created = vi.fn()

/** What the browser tells about the element: whether it is near, and its size, which is nothing while it is hidden. */
function tell(isIntersecting: boolean, size = 40) {
  act(() => {
    const entry = { isIntersecting, boundingClientRect: { width: size, height: size } } as IntersectionObserverEntry
    report([entry], {} as IntersectionObserver)
  })
}

function renderNear(options?: Parameters<typeof useIsNearScreen>[1]) {
  const ref = { current: document.createElement('div') }
  return renderHook(() => useIsNearScreen(ref, options))
}

describe('useIsNearScreen', () => {
  beforeEach(() => {
    vi.stubGlobal(
      'IntersectionObserver',
      class {
        observe = observe
        disconnect = disconnect
        constructor(callback: IntersectionObserverCallback, options: IntersectionObserverInit) {
          report = callback
          created(options)
        }
      },
    )
  })

  afterEach(() => {
    vi.unstubAllGlobals()
    vi.clearAllMocks()
  })

  it('follows the element as it comes near and goes far', () => {
    const { result } = renderNear({ margin: '100% 0px' })
    expect(result.current).toBe(false)
    expect(created).toHaveBeenCalledWith({ rootMargin: '100% 0px' })

    tell(true)
    expect(result.current).toBe(true)

    tell(false)
    expect(result.current).toBe(false)
  })

  it('takes an element hidden with its screen for far', () => {
    const { result } = renderNear()

    tell(true)
    tell(false, 0)

    expect(result.current).toBe(false)
  })

  it('keeps the last answer while hidden, when asked to', () => {
    const { result } = renderNear({ isKeptWhileHidden: true })

    tell(true)
    tell(false, 0)
    expect(result.current).toBe(true)

    tell(false)
    expect(result.current).toBe(false)
  })

  it('stops watching when it leaves', () => {
    const { unmount } = renderNear()

    unmount()

    expect(disconnect).toHaveBeenCalledOnce()
  })

  it('is true where nothing can tell', () => {
    vi.stubGlobal('IntersectionObserver', undefined)

    expect(renderNear().result.current).toBe(true)
  })
})
