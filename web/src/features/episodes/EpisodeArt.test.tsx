import { render } from '@testing-library/react'
import { describe, expect, it } from 'vitest'

import { EpisodeTile } from './EpisodeArt'

function renderTile(overrides: Partial<Parameters<typeof EpisodeTile>[0]> = {}) {
  const { container } = render(
    <EpisodeTile episodeNumber={7} progressPercent={0} isFinished={false} isLocked={false} {...overrides} />,
  )
  const tile = container.firstElementChild
  if (!(tile instanceof HTMLElement)) throw new Error('Expected the tile')
  return tile
}

describe('EpisodeTile', () => {
  it('is a 16:9 rounded picture with the episode number, hidden from screen readers', () => {
    const tile = renderTile()

    expect(tile.getAttribute('aria-hidden')).toBe('true')
    expect(tile.classList).toContain('aspect-video')
    expect(tile.classList).toContain('rounded-xl')
    expect(tile.textContent).toBe('7')
  })

  it('shows the lock of a Pro episode instead of the check of one listened', () => {
    const tile = renderTile({ isLocked: true, isFinished: true })

    expect(tile.querySelector('.lucide-lock')).not.toBeNull()
    expect(tile.querySelector('.lucide-check')).toBeNull()
  })

  it('checks an episode listened', () => {
    const tile = renderTile({ isFinished: true, progressPercent: 100 })

    expect(tile.querySelector('.lucide-check')).not.toBeNull()
    expect(tile.querySelector('.lucide-lock')).toBeNull()
  })

  it('draws how much was heard of an episode started, and no bar for one listened', () => {
    const started = renderTile({ progressPercent: 40 })
    expect(started.querySelector<HTMLElement>('[style]')?.style.width).toBe('40%')

    const listened = renderTile({ isFinished: true, progressPercent: 100 })
    expect(listened.querySelector('[style]')).toBeNull()
  })
})
