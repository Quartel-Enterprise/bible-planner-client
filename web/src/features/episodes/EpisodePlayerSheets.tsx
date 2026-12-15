import {
  AudioLines,
  Captions,
  ChevronRight,
  Gauge,
  Globe,
  ListVideo,
  MoonStar,
  UserRound,
  type LucideIcon,
} from 'lucide-react'
import type { ReactNode } from 'react'

import { SheetDialog } from '@/components/SheetDialog'
import { SwitchCard } from '@/components/SwitchCard'
import { Drawer, DrawerContent, DrawerHeader, DrawerTitle } from '@/components/ui/drawer'
import { isSleepTimerOption } from '@/features/listening/format'
import { ChoiceList } from '@/features/preferences/ChoiceList'
import { useMessages } from '@/i18n/I18nProvider'
import { useMediaQuery } from '@/lib/useMediaQuery'
import { useIsTopScreen } from '@/navigation/screenVisibility'
import type { EpisodePlayer, EpisodePlayerEvents, EpisodePlayerSheetKey } from './model'
import { clock } from './playerFormat'
import { useLanguageName, useSpeedText } from './usePlayerText'

/** Below the tablet layout: where the gear's sheets rise from the bottom as a drawer instead of a dialog. */
const PHONE_WIDTH_QUERY = '(max-width: 767px)'

/** A row of the settings that opens one of its choices, saying what it is set to. */
function ChoiceRow({ icon: Icon, title, value, onClick }: { icon: LucideIcon; title: string; value: string; onClick: () => void }) {
  return (
    <button
      type="button"
      aria-haspopup="dialog"
      className="flex items-center gap-3 rounded-2xl bg-muted/60 px-4 py-3 text-left outline-none hover:bg-muted focus-visible:ring-[3px] focus-visible:ring-ring/50"
      onClick={onClick}
    >
      <Icon aria-hidden className="size-5 shrink-0 text-muted-foreground" />
      <span className="flex-1 text-sm font-medium">{title}</span>
      <span className="text-sm text-muted-foreground tabular-nums">{value}</span>
      <ChevronRight aria-hidden className="size-4 text-muted-foreground" />
    </button>
  )
}

/** The gear's settings: the choices it opens, and what turns on and off in place. */
function SettingsContent({ player, events }: { player: EpisodePlayer; events: EpisodePlayerEvents }) {
  const { episodePlayer: strings } = useMessages()
  const speedText = useSpeedText()
  const languageName = useLanguageName()
  const remaining = player.sleepTimerRemainingSeconds
  return (
    <div className="flex flex-col gap-2">
      <ChoiceRow
        icon={Gauge}
        title={strings.speed}
        value={speedText(player.speed)}
        onClick={() => {
          events.handleSheetOpen('speed')
        }}
      />
      <SwitchCard
        icon={<Captions aria-hidden />}
        title={strings.subtitles}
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
      <ChoiceRow
        icon={Globe}
        title={strings.audioLanguage}
        value={languageName(player.language)}
        onClick={() => {
          events.handleSheetOpen('audio_language')
        }}
      />
      <ChoiceRow
        icon={MoonStar}
        title={strings.sleepTimer}
        value={
          remaining != null
            ? clock(remaining)
            : isSleepTimerOption(player.sleepTimerOption)
              ? strings.sleepTimerOptions[player.sleepTimerOption]
              : strings.sleepTimerOptions.off
        }
        onClick={() => {
          events.handleSheetOpen('sleep_timer')
        }}
      />
      <SwitchCard
        icon={<AudioLines aria-hidden />}
        title={strings.audioOnly}
        checked={player.isAudioOnly}
        onCheckedChange={(checked) => {
          events.handleAudioOnlyToggle(checked)
        }}
      />
      <SwitchCard
        icon={<ListVideo aria-hidden />}
        title={strings.autoPlayNext}
        checked={player.isAutoPlayNextEnabled}
        onCheckedChange={(checked) => {
          events.handleAutoPlayNextToggle(checked)
        }}
      />
    </div>
  )
}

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
  if (sheet === 'settings') return <SettingsContent player={player} events={events} />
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

/** A phone's sheet: shadcn/ui's drawer from the bottom, closed by a swipe down, a tap outside or Escape. */
function PhoneSheet({ title, onDismiss, children }: { title: string; onDismiss: () => void; children: ReactNode }) {
  const isTop = useIsTopScreen()
  return (
    <Drawer
      open={isTop}
      onOpenChange={(open) => {
        if (!open) onDismiss()
      }}
    >
      <DrawerContent aria-describedby={undefined}>
        <DrawerHeader className="group-data-[vaul-drawer-direction=bottom]/drawer-content:text-left">
          <DrawerTitle>{title}</DrawerTitle>
        </DrawerHeader>
        <div className="flex flex-col gap-6 overflow-y-auto px-4 pb-6">{children}</div>
      </DrawerContent>
    </Drawer>
  )
}

/*
 * Why: the player's sheets belong to its state rather than the back stack, so the ViewModel says which one is open: the
 * gear opens the settings, a choice there replaces them with its own sheet, picking a language, speed or timer closes it,
 * and the X, Escape, a swipe down or a click outside send the dismiss. A phone draws them as a drawer, wider windows as a
 * dialog.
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
  const isPhone = useMediaQuery(PHONE_WIDTH_QUERY)
  const titles: Record<EpisodePlayerSheetKey, string> = {
    settings: strings.settings,
    subtitles: strings.subtitles,
    audio_language: strings.audioLanguage,
    speed: strings.speed,
    sleep_timer: strings.sleepTimer,
  }
  const dismiss = () => {
    events.handleSheetDismiss()
  }
  const content = <SheetContent sheet={sheet} player={player} events={events} />
  if (isPhone) {
    return (
      <PhoneSheet key={sheet} title={titles[sheet]} onDismiss={dismiss}>
        {content}
      </PhoneSheet>
    )
  }
  return (
    <SheetDialog key={sheet} title={titles[sheet]} className="sm:max-w-md" onDismiss={dismiss}>
      {content}
    </SheetDialog>
  )
}
