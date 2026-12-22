import { MobileAppPresenter } from 'bibleplanner-shared'

import { useAction, usePresenter, useWatch } from '@/bridge/usePresenter'
import { toUint8Array } from '@/lib/bytes'
import { openExternalLink } from '@/lib/links'
import { MobileAppContent } from './MobileAppContent'

/** The dialog to get the phone app over the shared MobileAppViewModel, through its presenter. */
export function MobileAppDialog() {
  const presenter = usePresenter(() => new MobileAppPresenter())
  // Why: wrapped, so a failed read (null) is told apart from one still loading (useWatch's null).
  const loaded = useWatch(presenter, (p, onLoaded: (loaded: { image: Uint8Array | null }) => void) =>
    p.loadImage((bytes) => {
      onLoaded({ image: bytes ? toUint8Array(bytes) : null })
    }),
  )
  useAction<MobileAppPresenter, string>(presenter, (p, onOpenLink) => p.observeOpenLink(onOpenLink), openExternalLink)
  if (!presenter) return null
  return <MobileAppContent image={loaded ? loaded.image : undefined} events={presenter} />
}
