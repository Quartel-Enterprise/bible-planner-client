import { ExternalLink } from 'lucide-react'
import { useMemo } from 'react'

import { SheetDialog } from '@/components/SheetDialog'
import { Button } from '@/components/ui/button'
import type { RatingStore } from '@/features/profile/model'
import { useMessages } from '@/i18n/I18nProvider'
import { pngDataUrl } from '@/lib/bytes'
import { useOnce } from '@/lib/useOnce'

/** The stores the dialog opens, by their RatingStore name. */
export type MobileAppStore = RatingStore

/** The events the dialog sends: MobileAppPresenter's handle methods, or a test's fake. */
export interface MobileAppEvents {
  handleStoreClick(store: MobileAppStore): void
  handleDismiss(): void
}

interface Props {
  /** The QR code's PNG, undefined while it loads and null if it failed to. */
  image: Uint8Array | null | undefined
  events: MobileAppEvents
}

/*
 * Why: a computer's user gets the phone app by pointing the phone at one code, which opens that phone's own store, so
 * there is no picking between two codes; the code is dark on white in either theme so cameras read it best. The two
 * stores stay as buttons for who would rather open the listing here. A touch device (a phone or a tablet, upright or on
 * its side) can't scan a code on its own screen, so only the buttons show there. The dialog stays open until its ViewModel pops it, so closing it only sends the
 * dismiss event, once.
 */
export function MobileAppContent({ image, events }: Props) {
  const { mobileApp: strings, loading } = useMessages()
  const once = useOnce()
  const url = useMemo(() => (image ? pngDataUrl(image) : null), [image])
  const stores: { store: MobileAppStore; name: string }[] = [
    { store: 'APP_STORE', name: strings.appStore },
    { store: 'PLAY_STORE', name: strings.playStore },
  ]
  return (
    <SheetDialog
      title={strings.title}
      onDismiss={() => {
        once(() => {
          events.handleDismiss()
        })
      }}
      className="sm:max-w-sm"
    >
      <p className="text-sm text-muted-foreground">{strings.description}</p>
      <div className="hidden flex-col items-center gap-3 pointer-fine:flex">
        <div className="flex size-52 items-center justify-center rounded-2xl bg-white p-4">
          {url ? (
            <img src={url} alt={strings.qrDescription} className="size-full [image-rendering:pixelated]" />
          ) : (
            image !== null && (
              <p role="status" className="text-sm text-neutral-500">
                {loading}
              </p>
            )
          )}
        </div>
        <p className="text-center text-sm text-muted-foreground">{strings.qrInstruction}</p>
      </div>
      <div className="flex flex-col gap-2 sm:flex-row">
        {stores.map(({ store, name }) => (
          <Button
            key={store}
            variant="outline"
            className="flex-1 justify-between"
            onClick={() => {
              events.handleStoreClick(store)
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
