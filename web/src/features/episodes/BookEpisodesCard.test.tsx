import { fireEvent, render, screen, within } from '@testing-library/react'
import { describe, expect, it } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { BookEpisodesCard } from './BookEpisodesCard'
import type { BookEpisodesSectionState } from './model'
import { aSectionState, fakeSectionEvents } from './testData'

function renderCard(state: BookEpisodesSectionState | null) {
  const events = fakeSectionEvents()
  const view = render(<BookEpisodesCard state={state} events={events} />)
  return { events, ...view }
}

describe('BookEpisodesCard', () => {
  it('draws nothing while the book has no series to show', () => {
    expect(renderCard(aSectionState({ status: 'hidden', continueAction: null })).container.innerHTML).toBe('')
  })

  it('says the series is coming soon, with nothing to open', () => {
    renderCard(aSectionState({ status: 'coming_soon', continueAction: null }))

    expect(screen.getByRole('region', { name: 'Coming soon' }).textContent).toContain("This book's episodes are on the way.")
    expect(screen.queryByRole('button')).toBeNull()
  })

  it.each([
    ['before the presenter says anything', null],
    ['while the series loads', aSectionState({ status: 'loading', continueAction: null })],
  ])('stands in for the card %s', (_, state) => {
    const { container } = renderCard(state)

    expect(container.querySelector('[data-slot="skeleton"]')).not.toBeNull()
    expect(within(screen.getByRole('status')).getByText('Loading').closest('[aria-hidden]')).toBeNull()
    expect(screen.queryByRole('button')).toBeNull()
  })

  it("shows the series' size and how much was heard, and opens the series", () => {
    const { events } = renderCard(aSectionState())

    const card = screen.getByRole('region', { name: 'Series · 12 episodes' })
    expect(card.textContent).toContain('3 / 12 completed · 25%')
    fireEvent.click(screen.getByRole('button', { name: 'Series · 12 episodes' }))

    expect(events.handleCardClick).toHaveBeenCalledOnce()
    expect(events.handleContinueClick).not.toHaveBeenCalled()
  })

  it('goes on listening from its own button', () => {
    const { events } = renderCard(aSectionState())

    fireEvent.click(screen.getByRole('button', { name: 'Continue · Ep. 4' }))

    expect(events.handleContinueClick).toHaveBeenCalledOnce()
    expect(events.handleCardClick).not.toHaveBeenCalled()
  })

  it('says the button waits, under the same name', () => {
    renderCard(aSectionState({ isContinueLoading: true }))

    expect(screen.getByRole('button', { name: 'Continue · Ep. 4' }).getAttribute('aria-busy')).toBe('true')
    expect(screen.getByRole('status').textContent).toBe('Loading')
  })

  it('leaves the button out with nothing to play, and counts one episode', () => {
    renderCard(aSectionState({ episodeCount: 1, listenedCount: 0, percent: 0, continueAction: null }))

    expect(screen.getAllByRole('button').map((button) => button.textContent)).toEqual(['Series · 1 episode'])
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="es">
        <BookEpisodesCard state={aSectionState({ continueAction: { episodeNumber: 1, kind: 'start' } })} events={fakeSectionEvents()} />
      </I18nProvider>,
    )

    expect(screen.getByRole('button', { name: 'Serie · 12 episodios' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Empezar · Ep. 1' })).toBeTruthy()
    expect(screen.getByText('3 / 12 completados · 25%')).toBeTruthy()
  })

  it('marks a series heard to the end', () => {
    const view = renderCard(aSectionState({ listenedCount: 12, percent: 100, isCompleted: true }))
    expect(screen.getByText('Series complete')).toBeTruthy()

    view.rerender(<BookEpisodesCard state={aSectionState()} events={fakeSectionEvents()} />)

    expect(screen.queryByText('Series complete')).toBeNull()
  })
})
