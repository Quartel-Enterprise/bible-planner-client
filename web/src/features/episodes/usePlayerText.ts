import { useLocale, useMessages } from '@/i18n/I18nProvider'
import { isLocale } from '@/i18n/messages'

/** The speed as the sheets and the speed button word it: "1.25×", with the app language's decimal separator. */
export function useSpeedText(): (speed: number) => string {
  const { episodePlayer: strings } = useMessages()
  const format = new Intl.NumberFormat(useLocale(), { maximumFractionDigits: 2 })
  return (speed) => strings.speedValue(format.format(speed))
}

/** A language tag the player offers, named in the app's language; the tag itself for one the web doesn't know. */
export function useLanguageName(): (locale: string) => string {
  const { languageNames } = useMessages()
  return (locale) => (isLocale(locale) ? languageNames[locale] : locale)
}
