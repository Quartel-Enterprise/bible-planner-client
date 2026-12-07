import { ExternalLink } from 'lucide-react'

import { SheetDialog } from '@/components/SheetDialog'
import { Button } from '@/components/ui/button'
import { useMessages } from '@/i18n/I18nProvider'
import { useOnce } from '@/lib/useOnce'
import type { ProfileEvents, RatingStore } from './model'

/** What "Rate the app" asks on the web, which has no store of its own: each one opens its listing in a new tab. */
export function RateStoreDialog({ events }: { events: ProfileEvents }) {
  const { profile: strings } = useMessages()
  // Why: the dialog stays until the new state renders, so a second click would be tracked as another answer.
  const answer = useOnce()
  const stores: { store: RatingStore; name: string }[] = [
    { store: 'PLAY_STORE', name: strings.rateStore.playStore },
    { store: 'APP_STORE', name: strings.rateStore.appStore },
  ]
  return (
    <SheetDialog
      title={strings.rateAppOption}
      doneLabel={strings.rateStore.cancel}
      onDismiss={() => {
        answer(() => {
          events.handleRatingStoreChooserDismiss()
        })
      }}
      className="sm:max-w-sm"
    >
      <p className="text-sm text-muted-foreground">{strings.rateStore.message}</p>
      <div className="flex flex-col gap-2">
        {stores.map(({ store, name }) => (
          <Button
            key={store}
            variant="outline"
            className="justify-between"
            onClick={() => {
              answer(() => {
                events.handleRatingStoreClick(store)
              })
            }}
          >
            {name}
            <ExternalLink aria-hidden />
          </Button>
        ))}
      </div>
    </SheetDialog>
  )
}
