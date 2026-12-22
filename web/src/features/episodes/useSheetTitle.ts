import { useMessages } from '@/i18n/I18nProvider'
import type { EpisodePlayerSheetKey } from './model'

/** The sheet's name, its title in both places. */
export function useSheetTitle(sheet: EpisodePlayerSheetKey): string {
  const { episodePlayer: strings } = useMessages()
  const titles: Record<EpisodePlayerSheetKey, string> = {
    settings: strings.settings,
    audio_language: strings.audioLanguage,
    speed: strings.speed,
    sleep_timer: strings.sleepTimer,
    shortcuts: strings.shortcuts,
  }
  return titles[sheet]
}
