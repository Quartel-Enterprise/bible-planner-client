import { LabeledSwitch } from '@/components/LabeledSwitch'
import { useMessages } from '@/i18n/I18nProvider'

/** Saving a preference to the account: the switch's events, shared by the sheets that show it. */
export interface SyncEvents {
  handleSyncToggle(isOn: boolean): void
  handleSyncBlockedClick(): void
}

interface Props {
  isOn: boolean
  isLoggedIn: boolean
  description: string
  events: SyncEvents
}

/*
 * Why: saving a preference to the account needs one, so logged out the switch stays off and a click asks the
 * ViewModel to explain why (its login warning) instead of turning it on, as the shared row does.
 */
export function SyncToggle({ isOn, isLoggedIn, description, events }: Props) {
  const { preferences: strings } = useMessages()
  return (
    <LabeledSwitch
      title={strings.syncTitle}
      description={description}
      checked={isOn && isLoggedIn}
      onCheckedChange={(checked) => {
        if (isLoggedIn) {
          events.handleSyncToggle(checked)
        } else {
          events.handleSyncBlockedClick()
        }
      }}
      className={isLoggedIn ? undefined : 'opacity-60'}
    />
  )
}
