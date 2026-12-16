import { fireEvent, render, screen, within } from '@testing-library/react'
import { describe, expect, it } from 'vitest'

import type { BookTitles } from '@/bridge/useBookTitles'
import { I18nProvider } from '@/i18n/I18nProvider'
import { EpisodesContent } from './EpisodesContent'
import type { EpisodesState } from './model'
import type { OpenSeries } from './openSeries'
import { aBook, anEpisodesState, aContinue, fakeEpisodesEvents, titles } from './testData'

function renderContent(
  state: EpisodesState | null,
  { openSeries = null, bookTitles = titles }: { openSeries?: OpenSeries | null; bookTitles?: BookTitles | null } = {},
) {
  const events = fakeEpisodesEvents()
  render(<EpisodesContent state={state} titles={bookTitles} events={events} openSeries={openSeries} />)
  return events
}

function sectionTitles(): string[] {
  return screen.getAllByRole('heading', { level: 2 }).map((heading) => heading.textContent)
}

describe('EpisodesContent', () => {
  it('shows a loading status before the first state and while the series load', () => {
    renderContent(null)
    expect(screen.getByRole('status').textContent).toBe('Loading')

    renderContent(anEpisodesState({ status: 'loading', continueListening: null, groups: [] }))
    expect(screen.getAllByRole('status').map((status) => status.textContent)).toContain('Loading')
  })

  it('waits for the group titles', () => {
    renderContent(anEpisodesState(), { bookTitles: null })

    expect(screen.getByRole('status').textContent).toBe('Loading')
    expect(screen.queryByRole('heading', { level: 2 })).toBeNull()
  })

  it('offers to try again when the episodes fail to load', () => {
    const events = renderContent(anEpisodesState({ status: 'failed', continueListening: null, groups: [] }))

    expect(screen.getByRole('status').textContent).toContain("Couldn't load the episodes. Check your connection.")
    fireEvent.click(screen.getByRole('button', { name: 'Retry' }))
    expect(events.handleRetryClick).toHaveBeenCalledOnce()
  })

  it('says the app could not be verified when App Check refuses it', () => {
    const events = renderContent(anEpisodesState({ status: 'app_check_failed', continueListening: null, groups: [] }))

    expect(screen.getByRole('status').textContent).toContain("Couldn't verify this copy of the app")
    fireEvent.click(screen.getByRole('button', { name: 'Retry' }))
    expect(events.handleRetryClick).toHaveBeenCalledOnce()
  })

  it('lists the series by group, each with how much was heard', () => {
    renderContent(anEpisodesState())

    expect(sectionTitles()).toEqual(['Continue listening', 'Pentateuch', 'Gospels'])
    const pentateuch = screen.getByRole('region', { name: 'Pentateuch' })
    expect(within(pentateuch).getAllByRole('button').map((button) => button.textContent)).toEqual(['Genesis', 'Exodus'])
    expect(pentateuch.textContent).toContain('3 / 12 completed · 25%')
    expect(screen.getByRole('region', { name: 'Gospels' }).textContent).toContain('10 / 10 completed · 100%')
  })

  it('opens a series with the one open beside the list, which its own row leaves open', () => {
    const events = renderContent(anEpisodesState(), { openSeries: { bookId: 'GEN' } })

    const genesis = screen.getByRole('button', { name: 'Genesis' })
    expect(genesis.getAttribute('aria-current')).toBe('true')
    fireEvent.click(genesis)
    expect(events.handleBookClick).not.toHaveBeenCalled()

    fireEvent.click(screen.getByRole('button', { name: 'Exodus' }))
    expect(events.handleBookClick).toHaveBeenCalledWith('EXO', 'GEN')
  })

  it('opens a series with none open', () => {
    const events = renderContent(anEpisodesState())

    fireEvent.click(screen.getByRole('button', { name: 'John' }))

    expect(events.handleBookClick).toHaveBeenCalledWith('JHN', null)
  })

  it('plays the episode to continue from its card', () => {
    const events = renderContent(anEpisodesState())

    const card = screen.getByRole('region', { name: 'Continue listening' })
    expect(card.textContent).toContain('Genesis')
    expect(card.textContent).toContain('The flood')
    fireEvent.click(within(card).getByRole('button', { name: /Continue · Ep\. 4/ }))

    expect(events.handleContinueClick).toHaveBeenCalledOnce()
  })

  it('says a Pro episode to continue is one, and words a finished one to listen again', () => {
    renderContent(anEpisodesState({ continueListening: aContinue({ isLocked: true, kind: 'listen_again', isFinished: true }) }))

    const card = screen.getByRole('region', { name: 'Continue listening' })
    expect(within(card).getByRole('button').textContent).toContain('Listen again, Pro episode')
  })

  it('leaves the card out while searching, and says when no series matched', () => {
    renderContent(anEpisodesState({ searchQuery: 'xyz', continueListening: null, groups: [], isSearchEmpty: true }))

    expect(screen.queryByRole('region', { name: 'Continue listening' })).toBeNull()
    expect(screen.getByRole('status').textContent).toBe('No series found')
  })

  it('searches the series, and clears the search', () => {
    const events = renderContent(anEpisodesState())

    const search = screen.getByRole('searchbox', { name: 'Search series…' })
    fireEvent.change(search, { target: { value: 'gen' } })
    expect(events.handleSearchQueryChange).toHaveBeenCalledWith('gen')

    fireEvent.click(screen.getByRole('button', { name: 'Clear search' }))
    expect(events.handleSearchClear).toHaveBeenCalledOnce()
  })

  it('lists a book whose series is coming soon with nothing to open', () => {
    const events = renderContent(
      anEpisodesState({
        groups: [{ key: 'pentateuch', books: [aBook({ bookId: 'NUM', name: 'Numbers', listenedCount: 0, episodeCount: 0, percent: 0, isComingSoon: true })] }],
      }),
    )

    expect(screen.getByText('Numbers')).not.toBeNull()
    expect(screen.getByText('Coming soon')).not.toBeNull()
    expect(screen.queryByRole('button', { name: 'Numbers' })).toBeNull()
    expect(events.handleBookClick).not.toHaveBeenCalled()
  })

  it('offers to try again when the catalog failed and only downloaded series are listed', () => {
    const events = renderContent(anEpisodesState({ hasFailedSeries: true }))

    expect(screen.getByRole('status').textContent).toBe("Some series couldn't load.")
    fireEvent.click(screen.getByRole('button', { name: 'Retry' }))
    expect(events.handleRetryClick).toHaveBeenCalledOnce()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="pt-BR">
        <EpisodesContent state={anEpisodesState()} titles={titles} events={fakeEpisodesEvents()} openSeries={null} />
      </I18nProvider>,
    )

    expect(screen.getByRole('searchbox', { name: 'Pesquisar série…' })).toBeTruthy()
    expect(screen.getByRole('heading', { name: 'Continue ouvindo' })).toBeTruthy()
    expect(screen.getByText('3 / 12 concluídos · 25%')).toBeTruthy()
  })

  it('marks only the series heard to the end', () => {
    renderContent(anEpisodesState())

    const badges = screen.getAllByText('Series complete')
    expect(badges).toHaveLength(1)
    expect(badges[0]?.closest('li')?.textContent).toContain('John')
  })
})
