import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { EpisodeSeriesCompletedBadge, EpisodeSeriesCompletedDialog } from './EpisodeSeriesCompleted'

describe('EpisodeSeriesCompletedBadge', () => {
  it('says the series was all heard, in the provider locale', () => {
    render(
      <I18nProvider locale="pt-BR">
        <EpisodeSeriesCompletedBadge />
      </I18nProvider>,
    )

    expect(screen.getByText('Série concluída')).toBeTruthy()
  })
})

describe('EpisodeSeriesCompletedDialog', () => {
  it('shows nothing without a count to celebrate', () => {
    render(<EpisodeSeriesCompletedDialog bookName="Genesis" episodeCount={null} onDismiss={vi.fn()} />)

    expect(screen.queryByRole('alertdialog')).toBeNull()
  })

  it('celebrates the series and reports the count once the person closes it', () => {
    const onDismiss = vi.fn<(episodeCount: number) => void>()
    render(<EpisodeSeriesCompletedDialog bookName="Genesis" episodeCount={12} onDismiss={onDismiss} />)

    const dialog = screen.getByRole('alertdialog', { name: 'You finished Genesis!' })
    expect(dialog.textContent).toContain('You heard all 12 episodes of the series to the end.')
    fireEvent.click(screen.getByRole('button', { name: 'Amen' }))

    expect(onDismiss.mock.calls).toEqual([[12]])
    expect(screen.queryByRole('alertdialog')).toBeNull()
  })

  it("stays closed until the saved count catches up, and celebrates episodes published later", () => {
    const onDismiss = vi.fn<(episodeCount: number) => void>()
    const view = render(<EpisodeSeriesCompletedDialog bookName="Genesis" episodeCount={1} onDismiss={onDismiss} />)
    expect(screen.getByRole('alertdialog').textContent).toContain("You heard the series' only episode to the end.")
    fireEvent.click(screen.getByRole('button', { name: 'Amen' }))

    view.rerender(<EpisodeSeriesCompletedDialog bookName="Genesis" episodeCount={1} onDismiss={onDismiss} />)
    expect(screen.queryByRole('alertdialog')).toBeNull()
    view.rerender(<EpisodeSeriesCompletedDialog bookName="Genesis" episodeCount={2} onDismiss={onDismiss} />)

    expect(screen.getByRole('alertdialog')).toBeTruthy()
    expect(onDismiss.mock.calls).toEqual([[1]])
  })
})
