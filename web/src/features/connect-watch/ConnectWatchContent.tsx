import { LoaderCircle } from 'lucide-react'
import { useId } from 'react'

import { SheetDialog } from '@/components/SheetDialog'
import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import { keyedLookup } from '@/lib/keyed'
import { useEchoedText } from '@/lib/useEchoedText'
import { useOnce } from '@/lib/useOnce'
import type { ConnectWatchEvents, ConnectWatchState } from './model'
import { WatchCodeField } from './WatchCodeField'

/**
 * The connect watch sheet: the code the watch shows, typed in six cells, and the button that sends it. What went wrong
 * shows under the cells, and the code stays to be corrected.
 */
export function ConnectWatchContent({ state, events }: { state: ConnectWatchState; events: ConnectWatchEvents }) {
  const { connectWatch: strings } = useMessages()
  const once = useOnce()
  const messageId = useId()
  const [code, changeCode] = useEchoedText(
    state,
    (current) => current.code,
    (text) => {
      events.handleCodeChange(text)
    },
  )
  const { isBusy } = state
  const isOffline = state.status === 'offline'
  const problem = keyedLookup(strings.problems, state.status, null)
  return (
    <SheetDialog
      title={strings.title}
      className="sm:max-w-md"
      onDismiss={() => {
        once(() => {
          events.handleDismiss()
        })
      }}
    >
      <form
        className="flex flex-col gap-6"
        onSubmit={(event) => {
          event.preventDefault()
          if (state.isConnectEnabled) events.handleConnect()
        }}
      >
        <p className="text-sm text-muted-foreground">{strings.description}</p>
        <div className="flex flex-col gap-3">
          <WatchCodeField
            label={strings.codeLabel}
            code={code}
            isReadOnly={isBusy}
            isInvalid={problem !== null && !isOffline}
            messageId={problem === null ? undefined : messageId}
            onChange={(text) => {
              changeCode(events.toCode(text))
            }}
          />
          {problem !== null && (
            <p
              id={messageId}
              role={isOffline ? 'status' : 'alert'}
              className={isOffline ? 'text-center text-sm text-muted-foreground' : 'text-center text-sm text-destructive'}
            >
              {problem}
            </p>
          )}
        </div>
        <Button type="submit" size="lg" className="w-full" disabled={!state.isConnectEnabled} aria-busy={isBusy}>
          {isBusy && <LoaderCircle aria-hidden className="animate-spin" />}
          {isBusy ? strings.connecting : strings.connect}
        </Button>
      </form>
    </SheetDialog>
  )
}
