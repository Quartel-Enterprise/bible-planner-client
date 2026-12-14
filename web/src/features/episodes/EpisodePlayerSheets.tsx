import { Captions, UserRound } from 'lucide-react'

import { SheetDialog } from '@/components/SheetDialog'
import { SwitchCard } from '@/components/SwitchCard'
import { ChoiceList } from '@/features/preferences/ChoiceList'
import { isSleepTimerOption } from '@/features/listening/format'
import { useMessages } from '@/i18n/I18nProvider'
import type { EpisodePlayer, EpisodePlayerEvents, EpisodePlayerSheetKey } from './model'
import { clock } from './playerFormat'
import { useLanguageName, useSpeedText } from './usePlayerText'

function SheetContent({
  sheet,
  player,
  events,
}: {
  sheet: EpisodePlayerSheetKey
  player: EpisodePlayer
  events: EpisodePlayerEvents
}) {
  const { episodePlayer: strings } = useMessages()
  const speedText = useSpeedText()
  const languageName = useLanguageName()
  if (sheet === 'subtitles') {
    return (
      <div className="flex flex-col gap-2">
        <SwitchCard
          icon={<Captions aria-hidden />}
          title={strings.showSubtitles}
          checked={player.isSubtitlesEnabled}
          onCheckedChange={(checked) => {
            events.handleSubtitlesToggle(checked)
          }}
        />
        <SwitchCard
          icon={<UserRound aria-hidden />}
          title={strings.showSpeaker}
          description={strings.showSpeakerDescription}
          checked={player.isSpeakerNameShown}
          onCheckedChange={(checked) => {
            events.handleSpeakerNameToggle(checked)
          }}
        />
      </div>
    )
  }
  if (sheet === 'audio_language') {
    return (
      <>
        <ChoiceList
          label={strings.audioLanguage}
          value={player.language}
          choices={player.languages.map((locale) => ({ value: locale, label: languageName(locale) }))}
          onSelect={(locale) => {
            events.handleLanguageClick(locale)
          }}
        />
        <p className="-mt-3 text-xs text-muted-foreground">{strings.audioLanguageDescription}</p>
      </>
    )
  }
  if (sheet === 'speed') {
    return (
      <ChoiceList
        label={strings.speed}
        value={String(player.speed)}
        choices={player.speedOptions.map((speed) => ({ value: String(speed), label: speedText(speed) }))}
        onSelect={(speed) => {
          events.handleSpeedClick(Number(speed))
        }}
      />
    )
  }
  const remaining = player.sleepTimerRemainingSeconds
  return (
    <>
      <ChoiceList
        label={strings.sleepTimer}
        value={player.sleepTimerOption}
        choices={player.sleepTimerOptions
          .filter(isSleepTimerOption)
          .map((option) => ({ value: option, label: strings.sleepTimerOptions[option] }))}
        onSelect={(option) => {
          events.handleSleepTimerClick(option)
        }}
      />
      {remaining != null && (
        <p className="-mt-3 text-xs text-muted-foreground tabular-nums">{strings.sleepTimerRemaining(clock(remaining))}</p>
      )}
    </>
  )
}

/*
 * Why: the player's settings sheets belong to its state rather than the back stack, so the ViewModel says which one is
 * open: picking a language, speed or timer closes it there, and the X, Escape or a click outside send the dismiss.
 */
export function EpisodePlayerSheet({
  sheet,
  player,
  events,
}: {
  sheet: EpisodePlayerSheetKey
  player: EpisodePlayer
  events: EpisodePlayerEvents
}) {
  const { episodePlayer: strings } = useMessages()
  const titles: Record<EpisodePlayerSheetKey, string> = {
    subtitles: strings.subtitles,
    audio_language: strings.audioLanguage,
    speed: strings.speed,
    sleep_timer: strings.sleepTimer,
  }
  return (
    <SheetDialog
      title={titles[sheet]}
      className="sm:max-w-md"
      onDismiss={() => {
        events.handleSheetDismiss()
      }}
    >
      <SheetContent sheet={sheet} player={player} events={events} />
    </SheetDialog>
  )
}
