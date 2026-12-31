import { act } from '@testing-library/react'
import { vi } from 'vitest'

/** Lets that much time pass on the fake timers, for what a frame or a promise draws. */
export async function pass(ms: number) {
  // Why: act draws what changed only as it ends, so what a render starts is there before the time that counts.
  await act(() => vi.advanceTimersByTimeAsync(0))
  await act(() => vi.advanceTimersByTimeAsync(ms))
}
