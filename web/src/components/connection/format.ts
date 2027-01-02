import type { ConnectionCauseText, ConnectionMessages } from '@/i18n/messages'
import { keyedLookup } from '@/lib/keyed'

/** The title and the message of a cause's key; one Kotlin adds later reads as an answer that never came. */
export function connectionCauseText(cause: string, strings: ConnectionMessages): ConnectionCauseText {
  return keyedLookup(strings.causes, cause, strings.causes.unconfirmed)
}

/** The app's one line about an outage: what happened, then that nothing marked was lost (or that it may take longer). */
export function connectionNoticeText(cause: string, strings: ConnectionMessages): string {
  const { title } = connectionCauseText(cause, strings)
  return `${title}. ${cause === 'slow_network' ? strings.noticeSlow : strings.noticeSaved}`
}
