import { act, fireEvent, render, screen } from '@testing-library/react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { SeekSlider } from './SeekSlider'

function renderSlider(value: number) {
  const onSeek = vi.fn<(value: number) => void>()
  const view = render(
    <SeekSlider
      label="Position"
      value={value}
      max={100}
      isDisabled={false}
      resetKey="episode-1"
      valueText={(shown) => String(shown)}
      onSeek={onSeek}
    >
      {() => null}
    </SeekSlider>,
  )
  return { onSeek, view }
}

describe('SeekSlider', () => {
  beforeEach(() => {
    vi.useFakeTimers()
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('keeps the value of a drag started again right after letting go', () => {
    renderSlider(10)
    const slider = screen.getByRole<HTMLInputElement>('slider', { name: 'Position' })
    fireEvent.input(slider, { target: { value: '40' } })
    fireEvent.pointerUp(slider)

    fireEvent.input(slider, { target: { value: '60' } })
    act(() => {
      vi.advanceTimersByTime(1000)
    })

    expect(slider.value).toBe('60')
  })

  it('follows the playback again a moment after a drag that committed nothing', () => {
    renderSlider(10)
    const slider = screen.getByRole<HTMLInputElement>('slider', { name: 'Position' })
    fireEvent.input(slider, { target: { value: '40' } })
    fireEvent.pointerUp(slider)

    act(() => {
      vi.advanceTimersByTime(1000)
    })

    expect(slider.value).toBe('10')
  })

  it('seeks where it is let go', () => {
    const { onSeek } = renderSlider(10)

    fireEvent.change(screen.getByRole('slider', { name: 'Position' }), { target: { value: '70' } })

    expect(onSeek).toHaveBeenCalledWith(70)
  })
})
