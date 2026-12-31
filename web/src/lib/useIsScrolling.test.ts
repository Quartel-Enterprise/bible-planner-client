import { act, fireEvent, renderHook } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { useIsScrolling } from './useIsScrolling'

function pass(ms: number) {
  act(() => {
    vi.advanceTimersByTime(ms)
  })
}

describe('useIsScrolling', () => {
  beforeEach(() => {
    vi.useFakeTimers()
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('is true from the first movement until the page rests', () => {
    const { result } = renderHook(() => useIsScrolling())
    expect(result.current).toBe(false)

    fireEvent.scroll(document)
    pass(100)
    fireEvent.scroll(document)
    pass(100)
    expect(result.current).toBe(true)

    pass(100)
    expect(result.current).toBe(false)
  })

  it('hears a panel that scrolls', () => {
    const { result } = renderHook(() => useIsScrolling())
    const panel = document.body.appendChild(document.createElement('div'))

    fireEvent.scroll(panel)

    expect(result.current).toBe(true)
    panel.remove()
  })

  it('stays false while it is not enabled', () => {
    const { result } = renderHook(() => useIsScrolling(false))

    fireEvent.scroll(document)

    expect(result.current).toBe(false)
  })
})
