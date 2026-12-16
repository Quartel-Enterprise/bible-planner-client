import { cleanup, fireEvent, render, screen, within } from '@testing-library/react'
import { describe, expect, it } from 'vitest'

import { ScreenVisibilityContext } from '@/navigation/screenVisibility'
import { EpisodeSeriesContent } from './EpisodeSeriesContent'
import { SERIES_TITLE_ID, type EpisodeSeriesState } from './model'
import { aRow, aSeries, aSeriesState, fakeSeriesEvents } from './testData'

function renderContent(state: EpisodeSeriesState | null, isPanel = true) {
  const events = fakeSeriesEvents()
  render(<EpisodeSeriesContent state={state} bookName="Genesis" isPanel={isPanel} events={events} />)
  return events
}

function rowButton(title: string): HTMLElement {
  const button = screen.getAllByRole('button').find((element) => element.textContent.includes(title))
  if (!button) throw new Error(`No episode ${title}`)
  return button
}

describe('EpisodeSeriesContent', () => {
  it('names the series by its book while it loads', () => {
    renderContent(null)

    expect(screen.getByRole('heading', { level: 1, name: 'Genesis' }).id).toBe(SERIES_TITLE_ID)
    expect(screen.getByRole('status').textContent).toBe('Loading')
  })

  it('shows how much was heard and plays where the listening goes on', () => {
    const events = renderContent(aSeriesState())

    expect(screen.getByText('12 episodes')).toBeTruthy()
    expect(screen.getByText('3 / 12 completed · 25%')).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: 'Continue · Ep. 4' }))

    expect(events.handleContinueClick).toHaveBeenCalledOnce()
  })

  it('words the button to start a series and to hear a finished one again, and leaves it out with nothing to play', () => {
    renderContent(aSeriesState(aSeries({ continueAction: { episodeNumber: 1, kind: 'start' } })))
    expect(screen.getByRole('button', { name: 'Start · Ep. 1' })).toBeTruthy()
    cleanup()

    renderContent(aSeriesState(aSeries({ continueAction: { episodeNumber: 1, kind: 'listen_again' } })))
    expect(screen.getByRole('button', { name: 'Listen again' })).toBeTruthy()
    cleanup()

    renderContent(aSeriesState(aSeries({ bookId: 'EXO', bookName: 'Exodus', continueAction: null })))
    expect(screen.queryAllByRole('button', { name: /Continue|Start|Listen again/ })).toHaveLength(0)
  })

  it('lists the episodes by part, each with its chapters and length', () => {
    renderContent(aSeriesState())

    const parts = screen.getAllByRole('heading', { level: 2 }).map((heading) => heading.textContent)
    expect(parts).toEqual(['Introduction', 'The beginnings'])
    const introduction = within(screen.getByRole('region', { name: 'Introduction' }))
    expect(introduction.getByText('Before we start')).toBeTruthy()
    expect(rowButton('Before we start').textContent).toContain('Ep. 1')
    expect(rowButton('Before we start').textContent).toContain('12 min')
    expect(rowButton('Creation').textContent).toContain('Chapters 1–2 · 12 min')
    expect(rowButton('The fall').textContent).toContain('Chapter 3 · 12 min')
  })

  it('says which episode is Pro, listened or playing', () => {
    renderContent(aSeriesState())

    expect(rowButton('Creation').textContent).toContain(', Completed')
    expect(rowButton('The fall').textContent).toContain(', Playing')
    expect(rowButton('The flood').textContent).toContain(', Pro episode, Completed')
  })

  it('shows a lock rather than a play button on a Pro episode, and that the one playing plays rather than a pause', () => {
    renderContent(aSeriesState())

    const flood = rowButton('The flood').closest('li')
    expect(flood?.querySelectorAll('.lucide-lock')).toHaveLength(2)
    const fall = rowButton('The fall').closest('li')
    expect(fall?.querySelector('.lucide-audio-lines')).not.toBeNull()
    expect(fall?.querySelector('.lucide-pause')).toBeNull()
  })

  it('plays, pauses or unlocks an episode through the ViewModel', () => {
    const events = renderContent(aSeriesState())

    fireEvent.click(rowButton('The flood'))

    expect(events.handleEpisodeClick).toHaveBeenCalledWith(4)
  })

  it('marks an episode loading as busy', () => {
    renderContent(aSeriesState(aSeries({ parts: [{ titleKind: 'introduction', title: null, firstEpisode: null, lastEpisode: null, rows: [aRow({ playback: 'loading' })] }] })))

    expect(rowButton('In the beginning').getAttribute('aria-busy')).toBe('true')
  })

  it('offers to try again a series that failed to load', () => {
    const events = renderContent({ status: 'failed', series: null })

    expect(screen.getByRole('status').textContent).toContain("Couldn't load the episodes.")
    fireEvent.click(screen.getByRole('button', { name: 'Retry' }))
    expect(events.handleRetry).toHaveBeenCalledOnce()
  })

  it('says the app could not be verified when App Check refuses the series', () => {
    const events = renderContent({ status: 'app_check_failed', series: null })

    expect(screen.getByRole('status').textContent).toContain("Couldn't verify this copy of the app")
    fireEvent.click(screen.getByRole('button', { name: 'Retry' }))
    expect(events.handleRetry).toHaveBeenCalledOnce()
  })

  it('says a series is not out yet', () => {
    renderContent({ status: 'not_published', series: null })

    expect(screen.getByRole('status').textContent).toBe("This series isn't available yet.")
    expect(screen.queryByRole('button', { name: 'Retry' })).toBeNull()
  })

  it('goes back from the tab place and closes beside the list, once however often it is clicked', () => {
    const events = renderContent(aSeriesState())

    fireEvent.click(screen.getByRole('button', { name: 'Back' }))
    fireEvent.click(screen.getByRole('button', { name: 'Close' }))

    expect(events.handleBack).toHaveBeenCalledOnce()
    expect(events.handleClose).not.toHaveBeenCalled()
  })

  it('closes beside the list', () => {
    const events = renderContent(aSeriesState())

    fireEvent.click(screen.getByRole('button', { name: 'Close' }))

    expect(events.handleClose).toHaveBeenCalledOnce()
  })

  it("is a screen of its own over a book's page, with no close button", () => {
    renderContent(aSeriesState(), false)

    expect(screen.getByRole('heading', { level: 1, name: 'Genesis' }).id).not.toBe(SERIES_TITLE_ID)
    expect(screen.getByRole('navigation', { name: 'You are here' }).textContent).toContain('Episodes')
    expect(screen.queryByRole('button', { name: 'Close' })).toBeNull()
  })

  it('marks an unheard episode as listened and a heard one as not listened from its menu', () => {
    const events = renderContent(aSeriesState())

    fireEvent.keyDown(screen.getByRole('button', { name: 'More options, Ep. 3' }), { key: 'Enter' })
    fireEvent.click(within(screen.getByRole('menu')).getByRole('menuitem', { name: 'Mark as completed' }))
    fireEvent.keyDown(screen.getByRole('button', { name: 'More options, Ep. 2' }), { key: 'Enter' })
    fireEvent.click(within(screen.getByRole('menu')).getByRole('menuitem', { name: 'Mark as not completed' }))

    expect(events.handleListenedToggle.mock.calls).toEqual([
      [3, true],
      [2, false],
    ])
    expect(events.handleEpisodeClick).not.toHaveBeenCalled()
  })

  it('marks a series heard to the end', () => {
    renderContent(aSeriesState(aSeries({ listenedCount: 12, percent: 100, isCompleted: true })))

    expect(screen.getByText('Series complete')).toBeTruthy()
  })

  it('celebrates a finished series and reports it once the person closes it', () => {
    const events = renderContent(aSeriesState(aSeries({ isCompleted: true, pendingCelebrationEpisodeCount: 12 })))

    expect(screen.getByRole('alertdialog', { name: 'You finished Genesis!' })).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: 'Amen' }))

    expect(events.handleSeriesCompletedShown.mock.calls).toEqual([[12]])
  })

  it('keeps the celebration while another screen covers the series', () => {
    const events = fakeSeriesEvents()
    render(
      <ScreenVisibilityContext value={false}>
        <EpisodeSeriesContent
          state={aSeriesState(aSeries({ isCompleted: true, pendingCelebrationEpisodeCount: 12 }))}
          bookName="Genesis"
          isPanel
          events={events}
        />
      </ScreenVisibilityContext>,
    )

    expect(screen.queryByRole('alertdialog')).toBeNull()
    expect(events.handleSeriesCompletedShown).not.toHaveBeenCalled()
  })
})
