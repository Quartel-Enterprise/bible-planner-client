import {
  AudioLines,
  Captions,
  ChevronRight,
  Gauge,
  Globe,
  Keyboard,
  MoonStar,
  UserRound,
  type LucideIcon,
} from 'lucide-react'
import type { ReactNode } from 'react'

import { SwitchCard } from '@/components/SwitchCard'
import { Drawer, DrawerContent, DrawerHeader, DrawerTitle } from '@/components/ui/drawer'
import { isSleepTimerOption } from '@/features/listening/format'
import { ChoiceList } from '@/features/preferences/ChoiceList'
import { useMessages } from '@/i18n/I18nProvider'
import { cn } from '@/lib/utils'
import { useIsTopScreen } from '@/navigation/screenVisibility'
import { EpisodeSpeedControls } from './EpisodeSpeedControls'
import type { EpisodePlayer, EpisodePlayerEvents, EpisodePlayerSheetKey } from './model'
import { clock } from './playerFormat'
import { useSheetTitle } from './useSheetTitle'
import { useLanguageName, useSpeedText } from './usePlayerText'

/** A row of the panel over the video: no card of its own, and closer together, so the settings fit a small stage. */
const STAGE_ROW = 'min-h-10 rounded-lg bg-transparent px-2.5 py-1.5 @max-[34rem]:min-h-8 @max-[34rem]:py-1 hover:bg-white/10'

/** A row of the settings that opens one of its choices, saying what it is set to. */
function ChoiceRow({
  icon: Icon,
  title,
  value,
  className,
  onClick,
}: {
  icon: LucideIcon
  title: string
  value: string
  className?: string
  onClick: () => void
}) {
  return (
    <button
      type="button"
      aria-haspopup="dialog"
      className={cn(
        'flex items-center gap-3 rounded-2xl bg-muted/60 px-4 py-3 text-left outline-none hover:bg-muted focus-visible:ring-[3px] focus-visible:ring-ring/50',
        className,
      )}
      onClick={onClick}
    >
      <Icon aria-hidden className="size-5 shrink-0 text-muted-foreground" />
      <span className="flex-1 text-sm font-medium">{title}</span>
      <span className="text-sm text-muted-foreground tabular-nums">{value}</span>
      <ChevronRight aria-hidden className="size-4 text-muted-foreground" />
    </button>
  )
}

interface SettingsProps {
  player: EpisodePlayer
  events: EpisodePlayerEvents
  /** The panel over the video, whose rows are plain and short; a phone's drawer draws them as cards. */
  isInStage: boolean
}

/** The subtitles and who speaks, switched in place in the gear's settings. */
function SubtitleSwitches({ player, events, isInStage }: SettingsProps) {
  const { episodePlayer: strings } = useMessages()
  return (
    <>
      <SwitchCard
        className={isInStage ? STAGE_ROW : undefined}
        icon={<Captions aria-hidden />}
        title={strings.subtitles}
        checked={player.isSubtitlesEnabled}
        onCheckedChange={(checked) => {
          events.handleSubtitlesToggle(checked)
        }}
      />
      <SwitchCard
        className={isInStage ? STAGE_ROW : undefined}
        icon={<UserRound aria-hidden />}
        title={strings.showSpeaker}
        description={isInStage ? undefined : strings.showSpeakerDescription}
        checked={player.isSpeakerNameShown}
        onCheckedChange={(checked) => {
          events.handleSpeakerNameToggle(checked)
        }}
      />
    </>
  )
}

/** The gear's settings: the choices it opens, and what turns on and off in place. */
function SettingsContent({ player, events, isInStage }: SettingsProps) {
  const { episodePlayer: strings } = useMessages()
  const speedText = useSpeedText()
  const languageName = useLanguageName()
  const remaining = player.sleepTimerRemainingSeconds
  return (
    <div className={cn('flex flex-col', !isInStage && 'gap-2')}>
      <ChoiceRow
        className={isInStage ? STAGE_ROW : undefined}
        icon={Gauge}
        title={strings.speed}
        value={speedText(player.speed)}
        onClick={() => {
          events.handleSheetOpen('speed')
        }}
      />
      <SubtitleSwitches player={player} events={events} isInStage={isInStage} />
      <ChoiceRow
        className={isInStage ? STAGE_ROW : undefined}
        icon={Globe}
        title={strings.audioLanguage}
        value={languageName(player.language)}
        onClick={() => {
          events.handleSheetOpen('audio_language')
        }}
      />
      <ChoiceRow
        className={isInStage ? STAGE_ROW : undefined}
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
        className={isInStage ? STAGE_ROW : undefined}
        icon={<AudioLines aria-hidden />}
        title={strings.audioOnly}
        checked={player.isAudioOnly}
        onCheckedChange={(checked) => {
          events.handleAudioOnlyToggle(checked)
        }}
      />
      {/* Why: the drawer is the phone layout's, where there is seldom a keyboard to press the keys on. */}
      {isInStage && (
        <ChoiceRow
          className={STAGE_ROW}
          icon={Keyboard}
          title={strings.shortcuts}
          value=""
          onClick={() => {
            events.handleSheetOpen('shortcuts')
          }}
        />
      )}
    </div>
  )
}

/** What a sheet holds, for the phone's drawer and the panel over the video. */
export function EpisodeSheetContent({
  sheet,
  player,
  events,
  isInStage,
}: SettingsProps & { sheet: EpisodePlayerSheetKey }) {
  const { episodePlayer: strings } = useMessages()
  const languageName = useLanguageName()
  if (sheet === 'settings') return <SettingsContent player={player} events={events} isInStage={isInStage} />
  if (sheet === 'speed') return <EpisodeSpeedControls player={player} events={events} />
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
 * gear opens the settings, a choice there replaces them with its own sheet, and picking a language or timer closes it.
 * A phone draws them as a drawer, here; wider windows as a panel over the video (EpisodeStagePanel).
 */
export function EpisodePlayerDrawer({
  sheet,
  player,
  events,
}: {
  sheet: EpisodePlayerSheetKey
  player: EpisodePlayer
  events: EpisodePlayerEvents
}) {
  return (
    <PhoneSheet
      key={sheet}
      title={useSheetTitle(sheet)}
      onDismiss={() => {
        events.handleSheetDismiss()
      }}
    >
      <EpisodeSheetContent sheet={sheet} player={player} events={events} isInStage={false} />
    </PhoneSheet>
  )
}
