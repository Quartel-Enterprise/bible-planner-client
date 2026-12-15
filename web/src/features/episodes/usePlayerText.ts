import { useMemo } from 'react'

import { languageName } from '@/features/bible-version/format'
import { useLocale, useMessages } from '@/i18n/I18nProvider'

/**
 * The speed's number in the app language's decimals, up to two; minimumFractionDigits pads it where the speed panel
 * lines speeds up ("1.00" on top, "1.0" on a suggestion).
 */
export function useSpeedNumber(minimumFractionDigits = 0): (speed: number) => string {
  const locale = useLocale()
  // Why: the player renders ten times a second while it plays, so the format is built once per language.
  const format = useMemo(
    () => new Intl.NumberFormat(locale, { minimumFractionDigits, maximumFractionDigits: 2 }),
    [locale, minimumFractionDigits],
  )
  return (speed) => format.format(speed)
}

/** The speed as the sheets and the speed button word it: "1.25×", with the app language's decimal separator. */
export function useSpeedText(): (speed: number) => string {
  const { episodePlayer: strings } = useMessages()
  const speedNumber = useSpeedNumber()
  return (speed) => strings.speedValue(speedNumber(speed))
}

/** A language tag the player offers, named in the app's language; the tag itself for one the web doesn't know. */
export function useLanguageName(): (locale: string) => string {
  const { languageNames } = useMessages()
  return (locale) => languageName(locale, languageNames)
}
