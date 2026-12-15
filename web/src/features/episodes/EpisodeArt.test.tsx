import { fireEvent, render } from '@testing-library/react'
import { describe, expect, it } from 'vitest'

import { EpisodeSeriesTile, EpisodeTile } from './EpisodeArt'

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

const thumbnail = 'https://media.example/podcasts/genesis/00/v1/pt-BR/thumbnail.webp'

describe('EpisodeArt thumbnails', () => {
  it('shimmers while the thumbnail loads, then shows only the picture', () => {
    const tile = renderTile({ episodeNumber: 4, imageUrl: thumbnail })

    const image = tile.querySelector('img')
    expect(image?.getAttribute('src')).toBe(thumbnail)
    expect(tile.querySelector('[data-slot="skeleton"]')).not.toBeNull()
    expect(tile.textContent).toBe('')

    if (image) fireEvent.load(image)
    expect(tile.querySelector('[data-slot="skeleton"]')).toBeNull()
    expect(tile.textContent).toBe('')
  })

  it('falls back to the number seal when the thumbnail fails to load', () => {
    const tile = renderTile({ episodeNumber: 4, imageUrl: thumbnail })

    const image = tile.querySelector('img')
    if (image) fireEvent.error(image)

    expect(tile.querySelector('[data-slot="skeleton"]')).toBeNull()
    expect(tile.textContent).toBe('4')
  })

  it('draws the generic series tile when there is no cover', () => {
    const { container } = render(<EpisodeSeriesTile imageUrl={null} />)

    expect(container.querySelector('img')).toBeNull()
    expect(container.querySelector('svg')).not.toBeNull()
  })
})
