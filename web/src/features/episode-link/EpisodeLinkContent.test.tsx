import { fireEvent, render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import { ContinueInAppBanner } from './ContinueInAppBanner'
import { EpisodeLinkContent, type EpisodeLinkView } from './EpisodeLinkContent'

function renderLink(view: EpisodeLinkView, locale: 'en' | 'pt-BR' = 'en') {
  const handlers = { onProClick: vi.fn(), onIntroClick: vi.fn(), onSeeEpisodes: vi.fn(), onRetry: vi.fn() }
  render(
    <I18nProvider locale={locale}>
      <EpisodeLinkContent view={view} {...handlers} />
    </I18nProvider>,
  )
  return handlers
}

const locked: EpisodeLinkView = {
  status: 'locked',
  bookName: 'Gênesis',
  episodeNumber: 1,
  title: 'No princípio',
  introEpisodeNumber: 0,
}

describe('EpisodeLinkContent', () => {
  it('says a link is loading until its state arrives', () => {
    renderLink({ status: 'loading' })

    expect(screen.getByRole('status').textContent).toBe('Loading')
  })

  it('says an unavailable episode is not there and leads to the episodes', () => {
    const handlers = renderLink({ status: 'unavailable' }, 'pt-BR')

    expect(screen.getByRole('heading', { name: 'Este episódio não está disponível' })).toBeTruthy()
    expect(screen.getByText('O link pode estar incompleto, ou o episódio ainda não foi publicado.')).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: 'Ver episódios' }))

    expect(handlers.onSeeEpisodes).toHaveBeenCalledOnce()
  })

  it('offers a retry when the series could not load, as the Episodes tab does', () => {
    const handlers = renderLink({ status: 'failed', isAppCheckRejected: false })

    expect(screen.queryByText("This episode isn't available")).toBeNull()
    fireEvent.click(screen.getByRole('button', { name: 'Retry' }))

    expect(handlers.onRetry).toHaveBeenCalledOnce()
  })

  it('says the app could not be verified when App Check refuses the series', () => {
    renderLink({ status: 'failed', isAppCheckRejected: true })

    expect(screen.getByRole('status').textContent).toContain("Couldn't verify this copy of the app")
  })

  it('offers Pro and the free introduction for a locked episode', () => {
    const handlers = renderLink(locked, 'pt-BR')

    expect(screen.getByText('Episódio 1 · Pro')).toBeTruthy()
    expect(screen.getByRole('heading', { name: 'No princípio' })).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: 'Conhecer o Pro' }))
    fireEvent.click(screen.getByRole('button', { name: 'Ouvir o episódio 0' }))

    expect(handlers.onProClick).toHaveBeenCalledOnce()
    expect(handlers.onIntroClick).toHaveBeenCalledOnce()
  })

  it('offers only Pro when the book has no free introduction, and names the book when the title is missing', () => {
    renderLink({ ...locked, title: '', introEpisodeNumber: null })

    expect(screen.getByRole('heading', { name: 'Gênesis' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'See Pro' })).toBeTruthy()
    expect(screen.queryByRole('button', { name: /Listen to episode/ })).toBeNull()
  })
})

describe('ContinueInAppBanner', () => {
  it('opens the link in the app from its public address', () => {
    render(
      <I18nProvider locale="pt-BR">
        <ContinueInAppBanner href="https://www.bibleplanner.app/e/genesis/1?t=30" />
      </I18nProvider>,
    )

    const banner = screen.getByRole('complementary', { name: 'Continue no app' })
    expect(banner.textContent).toContain('Planner Bíblico')
    expect(screen.getByRole('link', { name: 'Abrir' }).getAttribute('href')).toBe(
      'https://www.bibleplanner.app/e/genesis/1?t=30',
    )
  })
})
