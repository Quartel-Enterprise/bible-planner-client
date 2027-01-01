import { logAnalyticsEvent, WebEvent } from '@/bridge/analytics'
import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'

/**
 * What a tab shows while another one runs the app, with the way to use it here instead. Without one, another page has
 * the database and can't be told to let go, so the screen asks to close it.
 */
export function OpenElsewhereScreen({ onTakeOver }: { onTakeOver?: () => void }) {
  const { openElsewhere } = useMessages()
  return (
    <main className="mx-auto flex min-h-svh max-w-md flex-col items-center justify-center gap-4 px-4 text-center">
      <h1 className="text-lg font-semibold">{openElsewhere.title}</h1>
      <p className="text-muted-foreground">{onTakeOver ? openElsewhere.message : openElsewhere.closeOthers}</p>
      {onTakeOver && (
        <Button
          onClick={() => {
            logAnalyticsEvent(WebEvent.tabTakeOverClicked)
            onTakeOver()
          }}
        >
          {openElsewhere.takeOver}
        </Button>
      )}
    </main>
  )
}
