import { fireEvent, render, screen, within } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import type { BookTitles } from '@/bridge/useBookTitles'
import { I18nProvider } from '@/i18n/I18nProvider'
import { EpisodesContent } from './EpisodesContent'
import type { EpisodesState } from './model'
import type { OpenSeries } from './openSeries'
import { aBook, anEpisodesState, aContinue, aRow, fakeEpisodesEvents, titles } from './testData'

function renderContent(
  state: EpisodesState | null,
  { openSeries = null, bookTitles = titles }: { openSeries?: OpenSeries | null; bookTitles?: BookTitles | null } = {},
) {
  const events = fakeEpisodesEvents()
  const view = render(<EpisodesContent state={state} titles={bookTitles} events={events} openSeries={openSeries} />)
  return Object.assign(events, { rerender: view.rerender })
}

function searchState(overrides: Partial<EpisodesState> = {}): EpisodesState {
  return anEpisodesState({ searchQuery: 'genesis 3', continueListening: null, ...overrides })
}

function openMenu(name: string): HTMLElement {
  fireEvent.keyDown(screen.getByRole('button', { name }), { key: 'Enter' })
  return screen.getByRole('menu')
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

  it('introduces the tab and its free introduction to someone who never heard an episode', () => {
    renderContent(
      anEpisodesState({
        continueListening: aContinue({
          episodeNumber: 0,
          title: 'Before We Begin',
          kind: 'start',
          reason: 'start',
          durationMinutes: 4,
          isTabIntroduced: false,
          isFree: true,
        }),
      }),
    )

    const card = screen.getByRole('region', { name: 'Start here' })
    expect(card.textContent).toContain('The introductions are free.')
    expect(card.textContent).toContain('Genesis · Introduction')
    expect(within(card).getByRole('button').textContent).toContain('Start · Free · 4 min')
  })

  it('opens the Pro episode listed under the one to play apart from it', () => {
    const events = renderContent(
      anEpisodesState({
        continueListening: aContinue({
          reason: 'reading_plan',
          bookName: 'John',
          proContinuation: { bookName: 'Genesis', episodeNumber: 1, title: 'In the Beginning' },
        }),
      }),
    )

    const card = screen.getByRole('region', { name: 'For your reading of John' })
    fireEvent.click(within(card).getByRole('button', { name: /Continue Genesis.*Ep\. 1 · In the Beginning.*Pro/ }))

    expect(events.handleProContinuationClick).toHaveBeenCalledOnce()
    expect(events.handleContinueClick).not.toHaveBeenCalled()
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

  describe('search', () => {
    afterEach(() => {
      vi.unstubAllGlobals()
    })

    it('lists the episodes a reference points at above the series, named with their book, and plays one', () => {
      const events = renderContent(
        searchState({
          searchEpisodes: [{ bookId: 'GEN', bookName: 'Genesis', row: aRow({ number: 3, title: 'The fall' }) }],
        }),
      )

      expect(sectionTitles()).toEqual(['Episodes', 'Pentateuch', 'Gospels'])
      const results = screen.getByRole('region', { name: 'Episodes' })
      const episode = within(results).getByRole('button', { name: /The fall/ })
      expect(episode.textContent).toContain('Genesis · Ep. 3')
      expect(within(results).queryByRole('button', { name: /More options/ })).toBeNull()
      fireEvent.click(episode)
      expect(events.handleSearchEpisodeClick).toHaveBeenCalledWith('GEN', 3)
    })

    it('plays the first episode a reference points at on Enter', () => {
      const events = renderContent(anEpisodesState())

      fireEvent.keyDown(screen.getByRole('searchbox'), { key: 'Enter' })

      expect(events.handleSearchSubmit).toHaveBeenCalledOnce()
    })

    it('says a chapter the book does not have', () => {
      renderContent(
        searchState({
          searchQuery: 'genesis 51',
          groups: [],
          searchNotice: { kind: 'chapter', bookName: 'Genesis', chapterNumber: 51, verseNumber: null, count: 50 },
        }),
      )

      expect(screen.getByRole('status').textContent).toContain('Genesis')
      expect(screen.getByRole('status').textContent).toContain('51')
    })

    it('shows the closest book to a typo, and a suggestion puts itself in the search field', () => {
      const events = renderContent(
        searchState({
          searchQuery: 'jo',
          searchCorrection: {
            shownName: 'John',
            typedQuery: 'jo',
            suggestions: [{ id: 'JOB', name: 'Job' }],
          },
        }),
      )

      expect(screen.getByRole('status').textContent).toBe('Showing John · you typed “jo”')
      fireEvent.click(screen.getByRole('button', { name: 'Job' }))

      expect(events.handleSearchSuggestionClick).toHaveBeenCalledWith('JOB')
      expect(screen.getByRole('searchbox')).toHaveProperty('value', 'Job')
    })

    it('says what it corrected above the notice of a chapter that book does not have', () => {
      renderContent(
        searchState({
          searchQuery: 'gnesis 51',
          groups: [],
          searchNotice: { kind: 'chapter', bookName: 'Genesis', chapterNumber: 51, verseNumber: null, count: 50 },
          searchCorrection: { shownName: 'Genesis', typedQuery: 'gnesis 51', suggestions: [] },
        }),
      )

      const [correction, notice] = screen.getAllByRole('status')
      expect(correction?.textContent).toBe('Showing Genesis · you typed “gnesis 51”')
      expect(notice?.textContent).toContain('51')
    })

    it('leaves the search field alone when the suggestion is no longer current', () => {
      const events = fakeEpisodesEvents()
      events.handleSearchSuggestionClick.mockReturnValue(false)
      render(
        <EpisodesContent
          state={searchState({
            searchQuery: 'jo',
            searchCorrection: { shownName: 'John', typedQuery: 'jo', suggestions: [{ id: 'JOB', name: 'Job' }] },
          })}
          titles={titles}
          events={events}
          openSeries={null}
        />,
      )

      fireEvent.click(screen.getByRole('button', { name: 'Job' }))

      expect(screen.getByRole('searchbox')).toHaveProperty('value', 'jo')
    })

    it('has a microphone only in a browser that recognizes speech, and sends a tap on it', () => {
      const withoutSpeech = render(
        <EpisodesContent state={anEpisodesState()} titles={titles} events={fakeEpisodesEvents()} openSeries={null} />,
      )
      expect(screen.queryByRole('button', { name: 'Search by voice' })).toBeNull()
      withoutSpeech.unmount()
      vi.stubGlobal('webkitSpeechRecognition', vi.fn())

      const events = renderContent(anEpisodesState())
      fireEvent.click(screen.getByRole('button', { name: 'Search by voice' }))

      expect(events.handleVoiceSearchClick).toHaveBeenCalledOnce()
    })

    it('shows what it heard while listening with the episodes hint, and Cancel stops it', () => {
      const events = renderContent(anEpisodesState({ voiceSearch: 'listening', voiceTranscript: 'Gênesis 3' }))
      const dialog = screen.getByRole('dialog')

      expect(within(dialog).getByText('“Gênesis 3”')).toBeTruthy()
      expect(within(dialog).getByText('Say a book or a chapter, like “Genesis 3”.')).toBeTruthy()
      fireEvent.click(within(dialog).getByRole('button', { name: 'Cancel' }))
      expect(events.handleVoiceSearchCancel).toHaveBeenCalledOnce()
    })

    it('puts the spoken text in the search field when it ends', () => {
      const events = renderContent(anEpisodesState({ voiceSearch: 'listening', voiceTranscript: 'Gênesis 3' }))

      events.rerender(
        <EpisodesContent
          state={searchState({ searchQuery: 'Gênesis 3' })}
          titles={titles}
          events={events}
          openSeries={null}
        />,
      )

      expect(screen.getByRole('searchbox')).toHaveProperty('value', 'Gênesis 3')
    })

    it('says where to allow a blocked microphone', () => {
      const events = renderContent(anEpisodesState({ voiceSearch: 'microphone_denied' }))

      expect(screen.getByRole('alertdialog').textContent).toContain('Microphone blocked')
      fireEvent.click(screen.getByRole('button', { name: 'OK' }))
      expect(events.handleMicrophoneDeniedDismiss).toHaveBeenCalledOnce()
    })
  })

  describe('sort and filter', () => {
    it('groups the filters by kind and reports a toggled one', () => {
      const events = renderContent(
        anEpisodesState({
          filters: [
            { type: 'old_testament', isSelected: false, group: 'testament' },
            { type: 'new_testament', isSelected: true, group: 'testament' },
            { type: 'in_progress', isSelected: false, group: 'progress' },
          ],
        }),
      )

      const menu = openMenu('Filter')

      expect(events.handleFilterMenuOpenChange).toHaveBeenCalledWith(true)
      expect(within(menu).getByText('Testament')).toBeTruthy()
      expect(within(menu).getByText('Progress')).toBeTruthy()
      expect(within(menu).queryByText('Downloads')).toBeNull()
      expect(within(menu).getByRole('menuitemcheckbox', { name: 'New Testament' }).getAttribute('aria-checked')).toBe(
        'true',
      )
      fireEvent.click(within(menu).getByRole('menuitemcheckbox', { name: 'In progress' }))
      expect(events.handleFilterToggle).toHaveBeenCalledWith('in_progress')
    })

    it('reports the order picked in the sort menu', () => {
      const events = renderContent(anEpisodesState())

      const menu = openMenu('Sort')
      fireEvent.click(within(menu).getByRole('menuitemcheckbox', { name: 'Alphabetical (Z-A)' }))

      expect(events.handleSortMenuOpenChange).toHaveBeenCalledWith(true)
      expect(events.handleSortOrderSelect).toHaveBeenCalledWith('alphabetical_descending')
    })

    it('lists the series by name without the groups while an order is on', () => {
      renderContent(
        anEpisodesState({
          groups: [],
          continueListening: null,
          sortOrder: 'alphabetical_ascending',
          sortedBooks: [aBook({ bookId: 'EXO', name: 'Exodus' }), aBook({ bookId: 'GEN', name: 'Genesis' })],
        }),
      )

      expect(screen.getByRole('button', { name: /Exodus/ })).toBeTruthy()
      expect(screen.getByRole('button', { name: /Genesis/ })).toBeTruthy()
    })

    it('says no series was found when the filters leave none', () => {
      renderContent(anEpisodesState({ groups: [], continueListening: null, isFilterEmpty: true }))

      expect(screen.getByText('No series found')).toBeTruthy()
    })
  })
})
