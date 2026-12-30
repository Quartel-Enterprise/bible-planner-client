import { fireEvent, render, screen, within } from '@testing-library/react'
import { describe, expect, it } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { BibleVersionContent } from './BibleVersionContent'
import { aState, aVersion, fakeEvents } from './testData'

function sheet(): HTMLElement {
  return screen.getByRole('dialog', { name: 'Bible Version' })
}

/** Radix opens a menu from the keyboard as from a click, and jsdom has no pointer events to click it with. */
function openFilterMenu() {
  fireEvent.keyDown(screen.getByRole('button', { name: 'Filter' }), { key: 'Enter' })
  return screen.getByRole('menu')
}

function rowOf(name: string): HTMLElement {
  const radio = screen.getByRole('radio', { name: new RegExp(name) })
  const row = radio.closest('label')?.parentElement
  if (!row) throw new Error(`No row for ${name}`)
  return row
}

describe('BibleVersionContent', () => {
  it('shows a loading status until the versions load', () => {
    render(<BibleVersionContent state={null} events={fakeEvents()} isDialog />)

    expect(within(sheet()).getByRole('status').textContent).toBe('Loading')
  })

  it('offers a retry when the versions fail to load', () => {
    const events = fakeEvents()
    render(<BibleVersionContent state={aState({ status: 'error', groups: [] })} events={events} />)

    fireEvent.click(screen.getByRole('button', { name: 'Try Again' }))

    expect(events.handleRetry).toHaveBeenCalledOnce()
  })

  it('groups the versions by language, with the selected one checked', () => {
    render(<BibleVersionContent state={aState()} events={fakeEvents()} />)

    expect(screen.getAllByRole('heading', { level: 3 }).map((heading) => heading.textContent)).toEqual([
      'Portuguese (Brazil)',
      'English',
    ])
    expect(screen.getByRole('radio', { name: /Almeida Corrigida Fiel/ }).getAttribute('aria-checked')).toBe('true')
    expect(screen.getByRole('radio', { name: /King James Version/ }).getAttribute('aria-checked')).toBe('false')
  })

  it('marks only the version picked on another device, which waits for its download', () => {
    const waiting = aVersion({ id: 'KJV', name: 'King James Version', isWaitingForDownload: true })
    render(
      <BibleVersionContent
        state={aState({ groups: [{ language: 'en', versions: [aVersion(), waiting] }] })}
        events={fakeEvents()}
      />,
    )

    const message = 'Chosen on another device. Used here once downloaded.'
    expect(within(rowOf('King James Version')).getByText(message)).toBeTruthy()
    expect(screen.getAllByText(message)).toHaveLength(1)
  })

  it('sends every pick once, the selected version included, as the apps do', () => {
    const events = fakeEvents()
    render(<BibleVersionContent state={aState()} events={events} />)

    fireEvent.click(screen.getByRole('radio', { name: /Almeida Corrigida Fiel/ }))
    fireEvent.click(screen.getByRole('radio', { name: /King James Version/ }))

    expect(events.handleSelect.mock.calls).toEqual([['ACF'], ['KJV']])
  })

  it('turns syncing off when signed in', () => {
    const events = fakeEvents()
    render(<BibleVersionContent state={aState({ isSyncEnabled: true, isLoggedIn: true })} events={events} />)

    fireEvent.click(screen.getByRole('switch', { name: 'Sync across devices' }))

    expect(events.handleSyncToggle.mock.calls).toEqual([[false]])
    expect(events.handleSyncBlockedClick).not.toHaveBeenCalled()
  })

  it('keeps syncing off when logged out, asking the ViewModel to explain instead', () => {
    const events = fakeEvents()
    render(<BibleVersionContent state={aState({ isSyncEnabled: true, isLoggedIn: false })} events={events} />)

    const toggle = screen.getByRole('switch', { name: 'Sync across devices' })
    expect(toggle.getAttribute('aria-checked')).toBe('false')
    fireEvent.click(toggle)

    expect(events.handleSyncBlockedClick).toHaveBeenCalledOnce()
    expect(events.handleSyncToggle).not.toHaveBeenCalled()
  })

  it('offers the actions each download state allows', () => {
    const events = fakeEvents()
    const state = aState({
      groups: [
        {
          language: 'en',
          versions: [
            aVersion({ id: 'KJV', name: 'King James Version' }),
            aVersion({ id: 'ASV', name: 'American Standard', downloadStatus: 'downloading', progress: 0.5 }),
            aVersion({ id: 'WEB', name: 'World English', downloadStatus: 'paused', progress: 0.2 }),
            aVersion({ id: 'BSB', name: 'Berean Standard', downloadStatus: 'downloaded', hasPendingUpdate: true }),
            aVersion({ id: 'YLT', name: 'Young Literal', downloadStatus: 'downloaded' }),
          ],
        },
      ],
    })
    render(<BibleVersionContent state={state} events={events} />)

    fireEvent.click(within(rowOf('King James Version')).getByRole('button', { name: 'Download' }))
    fireEvent.click(within(rowOf('American Standard')).getByRole('button', { name: 'Pause' }))
    fireEvent.click(within(rowOf('World English')).getByRole('button', { name: 'Resume' }))
    fireEvent.click(within(rowOf('World English')).getByRole('button', { name: 'Delete' }))
    fireEvent.click(within(rowOf('Berean Standard')).getByRole('button', { name: 'Update' }))
    fireEvent.click(within(rowOf('Young Literal')).getByRole('button', { name: 'Delete' }))

    expect(events.handleDownload.mock.calls).toEqual([['KJV']])
    expect(events.handlePause.mock.calls).toEqual([['ASV']])
    expect(events.handleResume.mock.calls).toEqual([['WEB']])
    expect(events.handleUpdate.mock.calls).toEqual([['BSB']])
    expect(events.handleDelete.mock.calls).toEqual([['WEB'], ['YLT']])
    expect(events.handleSelect).not.toHaveBeenCalled()
    expect(within(rowOf('American Standard')).getByRole('progressbar')).toBeTruthy()
    expect(within(rowOf('Berean Standard')).queryByRole('button', { name: 'Delete' })).toBeNull()
  })

  it('dismisses once from the X, ignoring Escape while the ViewModel pops it', () => {
    const events = fakeEvents()
    render(<BibleVersionContent state={aState()} events={events} isDialog />)

    fireEvent.click(screen.getByRole('button', { name: 'Close' }))
    fireEvent.keyDown(sheet(), { key: 'Escape' })

    expect(events.handleDismiss).toHaveBeenCalledOnce()
  })

  it('shows its strings in the provider locale', () => {
    render(
      <I18nProvider locale="es">
        <BibleVersionContent state={aState()} events={fakeEvents()} isDialog />
      </I18nProvider>,
    )

    expect(screen.getByRole('dialog', { name: 'Versión de la Biblia' })).toBeTruthy()
    expect(screen.getByRole('heading', { name: 'Portugués (Brasil)' })).toBeTruthy()
  })

  it('is a screen with no dialog on a narrow window', () => {
    render(<BibleVersionContent state={aState()} events={fakeEvents()} />)

    expect(screen.queryByRole('dialog')).toBeNull()
    expect(screen.getByRole('searchbox', { name: 'Search versions' })).toBeTruthy()
  })

  it('sends every keystroke of the search, and an empty query from its clear button', () => {
    const events = fakeEvents()
    render(<BibleVersionContent state={aState()} events={events} />)
    const field = screen.getByRole('searchbox', { name: 'Search versions' })

    fireEvent.change(field, { target: { value: 'a' } })
    fireEvent.change(field, { target: { value: 'ar' } })
    fireEvent.click(screen.getByRole('button', { name: 'Clear search' }))

    expect(events.handleSearchQueryChange.mock.calls).toEqual([['a'], ['ar'], ['']])
  })

  it('marks the active filters, grouping the languages, and reports opening the menu', () => {
    const events = fakeEvents()
    render(
      <BibleVersionContent
        state={aState({
          filterOptions: [
            { type: 'downloaded', isSelected: true, group: 'downloads' },
            { type: 'pt-BR', isSelected: false, group: 'language' },
            { type: 'en', isSelected: true, group: 'language' },
          ],
          isFiltering: true,
        })}
        events={events}
      />,
    )
    const menu = openFilterMenu()

    expect(events.handleFilterMenuOpenChange).toHaveBeenCalledWith(true)
    expect(within(menu).getByRole('menuitemcheckbox', { name: 'Downloaded' }).getAttribute('aria-checked')).toBe('true')
    const languages = within(menu).getByRole('group', { name: 'Language' })
    expect(within(languages).getByRole('menuitemcheckbox', { name: 'English' }).getAttribute('aria-checked')).toBe('true')
    expect(
      within(languages).getByRole('menuitemcheckbox', { name: 'Portuguese (Brazil)' }).getAttribute('aria-checked'),
    ).toBe('false')
  })

  it('toggles the downloaded filter and a language from the menu', () => {
    const events = fakeEvents()
    render(<BibleVersionContent state={aState()} events={events} />)

    fireEvent.click(within(openFilterMenu()).getByRole('menuitemcheckbox', { name: 'Downloaded' }))
    fireEvent.click(within(openFilterMenu()).getByRole('menuitemcheckbox', { name: 'Portuguese (Brazil)' }))

    expect(events.handleFilterToggle.mock.calls).toEqual([['downloaded'], ['pt-BR']])
  })

  it('offers to clear a search that matches nothing, which also empties the field', () => {
    const events = fakeEvents()
    render(
      <BibleVersionContent state={aState({ groups: [], searchQuery: 'xyz', hasNoResults: true })} events={events} />,
    )

    expect(screen.getByText('Nothing matches “xyz”.')).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: 'Clear filters' }))

    expect(events.handleClearFilters).toHaveBeenCalledOnce()
    expect(screen.getByRole<HTMLInputElement>('searchbox', { name: 'Search versions' }).value).toBe('')
  })

  it('names the closest version a typo shows and puts a tapped suggestion in the field', () => {
    const events = fakeEvents()
    render(
      <BibleVersionContent
        state={aState({
          searchQuery: 'nova versao internacionall',
          searchCorrection: {
            shownName: 'Nova Versão Internacional',
            typedQuery: 'nova versao internacionall',
            suggestions: [{ id: 'NVT', name: 'Nova Versão Transformadora' }],
          },
        })}
        events={events}
      />,
    )

    expect(screen.getByRole('status').textContent).toBe(
      'Showing Nova Versão Internacional · you typed “nova versao internacionall”',
    )
    fireEvent.click(screen.getByRole('button', { name: 'Nova Versão Transformadora' }))

    expect(events.handleSearchSuggestionClick).toHaveBeenCalledWith('NVT')
    expect(screen.getByRole<HTMLInputElement>('searchbox', { name: 'Search versions' }).value).toBe(
      'Nova Versão Transformadora',
    )
  })

  it('keeps the field as typed when the suggestion is no longer on screen', () => {
    const events = fakeEvents()
    events.handleSearchSuggestionClick.mockReturnValue(false)
    render(
      <BibleVersionContent
        state={aState({
          searchQuery: 'kjb',
          searchCorrection: {
            shownName: 'King James Version',
            typedQuery: 'kjb',
            suggestions: [{ id: 'KJ21', name: 'King James 21' }],
          },
        })}
        events={events}
      />,
    )

    fireEvent.click(screen.getByRole('button', { name: 'King James 21' }))

    expect(screen.getByRole<HTMLInputElement>('searchbox', { name: 'Search versions' }).value).toBe('kjb')
  })

  it('says the filters, not the search, hide every version', () => {
    render(
      <BibleVersionContent
        state={aState({ groups: [], isFiltering: true, hasNoResults: true })}
        events={fakeEvents()}
      />,
    )

    expect(screen.getByText('No version matches the filters you picked.')).toBeTruthy()
  })
})
