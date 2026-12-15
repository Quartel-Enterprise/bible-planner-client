import { useCallback, useEffect, useState } from 'react'

import { clearPendingLink, publicUrl, type AddressLink, type EpisodeLink, type LinkStorage } from './link'

/** The part of a back stack entry the link reads. */
interface StackRoute {
  readonly id: string
  readonly kind: string
}

/** The "Continue in the app" banner's link, and the player it opened once there is one. */
interface Banner {
  readonly link: EpisodeLink
  readonly playerId: string | null
}

export interface EpisodeLinkState {
  /** The link the address held, while it waits to be opened; null once it is done or there was none. */
  readonly link: AddressLink
  /** Whether the link shows in place of the main screen: nothing is pushed over it. */
  readonly isShown: boolean
  /** The banner's Open address while it shows, null when it doesn't. */
  readonly bannerHref: string | null
  /** The link's player is on the back stack: the link is done, its banner stays over that player. */
  readonly onOpened: () => void
  /** The person left the link (Ver episódios, a tab): link and banner go. */
  readonly onDismiss: () => void
  /** The link can't open (no such episode): its screen stays, the banner goes, as the app couldn't open it either. */
  readonly onUnavailable: () => void
}

/**
 * A share link's life in the app (see link.ts): it shows over the main screen until its player opens, or the person
 * leaves it. Anything pushed over the main screen meanwhile (the paywall it opens, the stack a web sign-in brings back)
 * shows instead, with the link waiting under it, so closing the paywall comes back to the link and buying Pro there
 * opens it. On a phone-width screen, the "Continue in the app" banner shows over the link and over the player it opened,
 * until that player leaves the back stack.
 */
export function useEpisodeLink(
  addressLink: AddressLink,
  stack: readonly StackRoute[] | null,
  shownId: string | undefined,
  isPhone: boolean,
  storage: LinkStorage,
): EpisodeLinkState {
  const [link, setLink] = useState(addressLink)
  const [banner, setBanner] = useState<Banner | null>(
    addressLink?.kind === 'link' ? { link: addressLink.link, playerId: null } : null,
  )
  const player = stack?.find((route) => route.kind === 'episode_player')
  // Why: the back stack may show the player before the link's own state says it opened it, which ends the link too.
  if (link !== null && player !== undefined) setLink(null)
  // Why: the first player after the link is the one it opened (its episode, or the free introduction it offered).
  if (banner !== null && banner.playerId === null && player !== undefined) setBanner({ ...banner, playerId: player.id })
  if (banner?.playerId != null && stack?.some((route) => route.id === banner.playerId) === false) setBanner(null)
  const hasPlayer = player !== undefined
  useEffect(() => {
    if (hasPlayer) clearPendingLink(storage)
  }, [hasPlayer, storage])
  const onOpened = useCallback(() => {
    clearPendingLink(storage)
    setLink(null)
  }, [storage])
  const onDismiss = useCallback(() => {
    clearPendingLink(storage)
    setLink(null)
    setBanner((current) => (current?.playerId == null ? null : current))
  }, [storage])
  const onUnavailable = useCallback(() => {
    setBanner((current) => (current?.playerId == null ? null : current))
  }, [])
  const isShown = link !== null && !hasPlayer && stack?.length === 1
  const isBannerShown =
    banner !== null && isPhone && (banner.playerId === null ? isShown : shownId === banner.playerId)
  return {
    link,
    isShown,
    bannerHref: isBannerShown ? publicUrl(banner.link) : null,
    onOpened,
    onDismiss,
    onUnavailable,
  }
}
