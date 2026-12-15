import { act, renderHook } from '@testing-library/react'
import type { ReactNode } from 'react'
import { describe, expect, it, vi } from 'vitest'

import { I18nProvider } from '@/i18n/I18nProvider'
import type { Locale } from '@/i18n/messages'

import { useBookNames, type BookNamesLoader } from './useBookNames'

/** Stands in for the shared library's loadBookNames: it keeps the callback until the test delivers the names. */
function fakeLoader() {
  let deliver: Parameters<BookNamesLoader>[1] | null = null
  const reads = vi.fn()
  const load: BookNamesLoader = (locale, onLoaded) => {
    reads(locale)
    deliver = onLoaded
    return { cancel: () => undefined }
  }
  return {
    load,
    reads,
    deliver: async (names: { id: string; name: string }[]) => {
      await act(async () => {
        deliver?.(names)
        await Promise.resolve()
      })
    },
  }
}

describe('useBookNames', () => {
  it('is empty until the names arrive, then keys them by book id', async () => {
    const loader = fakeLoader()
    const { result } = renderHook(() => useBookNames(loader.load))

    expect(result.current.size).toBe(0)
    await loader.deliver([
      { id: 'GEN', name: 'Genesis' },
      { id: 'EXO', name: 'Exodus' },
    ])

    expect(result.current.get('GEN')).toBe('Genesis')
    expect(result.current.get('EXO')).toBe('Exodus')
  })

  it('reads the names once, and a later screen starts from them', async () => {
    const loader = fakeLoader()
    const first = renderHook(() => useBookNames(loader.load))
    await loader.deliver([{ id: 'GEN', name: 'Genesis' }])
    first.unmount()

    const { result } = renderHook(() => useBookNames(loader.load))

    expect(result.current.get('GEN')).toBe('Genesis')
    expect(loader.reads).toHaveBeenCalledOnce()
  })

  it('shares a read still running with a screen mounted meanwhile', async () => {
    const loader = fakeLoader()
    const first = renderHook(() => useBookNames(loader.load))
    first.unmount()
    const { result } = renderHook(() => useBookNames(loader.load))

    await loader.deliver([{ id: 'GEN', name: 'Genesis' }])

    expect(result.current.get('GEN')).toBe('Genesis')
    expect(loader.reads).toHaveBeenCalledOnce()
  })

  it('takes names a loader delivers at once', async () => {
    const load: BookNamesLoader = (_locale, onLoaded) => {
      onLoaded([{ id: 'RUT', name: 'Ruth' }])
      return { cancel: () => undefined }
    }
    const { result } = renderHook(() => useBookNames(load))

    await act(async () => {
      await Promise.resolve()
    })

    expect(result.current.get('RUT')).toBe('Ruth')
  })

  it('reads the names again in the language the user picks, and keeps the old ones until they arrive', async () => {
    const loader = fakeLoader()
    const app = localeWrapper('en')
    const { result, rerender } = renderHook(() => useBookNames(loader.load), { wrapper: app.wrapper })
    await loader.deliver([{ id: 'GEN', name: 'Genesis' }])

    app.locale = 'pt-BR'
    rerender()

    expect(loader.reads).toHaveBeenLastCalledWith('pt-BR')
    expect(result.current.get('GEN')).toBe('Genesis')
    await loader.deliver([{ id: 'GEN', name: 'Gênesis' }])
    expect(result.current.get('GEN')).toBe('Gênesis')
  })

  it('reads each language once, so going back to one reuses its names', async () => {
    const loader = fakeLoader()
    const app = localeWrapper('en')
    const { result, rerender } = renderHook(() => useBookNames(loader.load), { wrapper: app.wrapper })
    await loader.deliver([{ id: 'GEN', name: 'Genesis' }])
    app.locale = 'es'
    rerender()
    await loader.deliver([{ id: 'GEN', name: 'Génesis' }])

    app.locale = 'en'
    rerender()
    await act(async () => {
      await Promise.resolve()
    })

    expect(result.current.get('GEN')).toBe('Genesis')
    expect(loader.reads).toHaveBeenCalledTimes(2)
  })

  it('drops the names of a previous loader while the new one reads', async () => {
    const first = fakeLoader()
    const second = fakeLoader()
    const { result, rerender } = renderHook(({ load }) => useBookNames(load), {
      initialProps: { load: first.load },
    })
    await first.deliver([{ id: 'GEN', name: 'Genesis' }])

    rerender({ load: second.load })

    expect(result.current.size).toBe(0)
    await second.deliver([{ id: 'EXO', name: 'Exodus' }])
    expect(result.current.get('EXO')).toBe('Exodus')
  })
})

/** Gives the hook the app language the test sets, which a rerender then hands it. */
function localeWrapper(initial: Locale) {
  const app = {
    locale: initial,
    wrapper: ({ children }: { children: ReactNode }) => <I18nProvider locale={app.locale}>{children}</I18nProvider>,
  }
  return app
}
