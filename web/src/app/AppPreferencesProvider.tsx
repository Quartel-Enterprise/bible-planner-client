import { AppPreferencesPresenter, type JsAppPreferences } from 'bibleplanner-shared'
import { useEffect, type ReactNode } from 'react'

import { usePresenter, useWatch } from '@/bridge/usePresenter'
import { I18nProvider, useLocale } from '@/i18n/I18nProvider'
import { applyDocumentLocale } from '@/i18n/locale'
import { useAppliedPreferences } from './appearance'

/*
 * Why: the theme and language sheets only store the user's choice, which the app root applies on the other platforms.
 * This is the web's root: it paints the page in the stored theme and contrast and gives the screens the stored
 * language. Until the preferences load, the strings stay in the browser's language the outer provider picked. Book
 * names, titles and synopses are bundled strings of the shared code, which the presenter moves to the stored language
 * before this hears of it; the screens read them again for the new locale.
 */
export function AppPreferencesProvider({ children }: { children: ReactNode }) {
  const presenter = usePresenter(() => new AppPreferencesPresenter())
  const preferences = useWatch(presenter, (p, onChange: (preferences: JsAppPreferences) => void) =>
    p.observePreferences(onChange),
  )
  const locale = useAppliedPreferences(preferences, useLocale())
  useEffect(() => {
    applyDocumentLocale(locale)
  }, [locale])
  return <I18nProvider locale={locale}>{children}</I18nProvider>
}
