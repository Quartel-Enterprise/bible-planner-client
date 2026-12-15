import { useCallback, useState } from 'react'

import { clearPendingLink, publicUrl, type AddressLink, type EpisodeLink, type LinkStorage } from './link'

/** The part of a back stack entry the link reads. */
interface StackRoute {
  readonly id: string
  readonly kind: string
}

/**
 * The "Continue in the app" banner's link. isOpened: the link opened its player, whose entry (playerId) the banner then
 * follows; null until that entry is on the stack.
 */
interface Banner {
  readonly link: EpisodeLink
  readonly isOpened: boolean
  readonly playerId: string | null
}

export interface EpisodeLinkState {
  /** The link the address held, while it waits to be opened; null once it is done or there was none. */
  readonly link: AddressLink
  /** Whether the link shows in place of the main screen: nothing is pushed over it. */
  readonly isShown: boolean
  /** The banner's Open address while it shows, null when it doesn't. */
  readonly bannerHref: string | null
  /** The link opened its player: the link is done, its banner stays over that player. */
  readonly onOpened: () => void
  /** The person left the link (Ver episódios, a tab): link and banner go. */
  readonly onDismiss: () => void
  /** The link can't open (no such episode): its screen stays, the banner goes, as the app couldn't open it either. */
  readonly onUnavailable: () => void
}

/**
 * A share link's life in the app (see link.ts): it shows over the main screen until it says it opened its player, or
 * the person leaves it. Anything pushed over the main screen meanwhile (the paywall it opens, a player the mini player
 * opens, the stack a web sign-in brings back) shows instead, with the link waiting under it, so closing the paywall
 * comes back to the link and buying Pro there opens it. On a phone-width screen, the "Continue in the app" banner shows
 * over the link and over the player it opened, until that player leaves the back stack.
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
    addressLink?.kind === 'link' ? { link: addressLink.link, isOpened: false, playerId: null } : null,
  )
  // Why: the link's player is the one on top of the stack once it said it opened it, whichever arrives first.
  const topPlayer = stack?.filter((route) => route.kind === 'episode_player').at(-1)
  if (banner?.isOpened === true && banner.playerId === null && topPlayer !== undefined) {
    setBanner({ ...banner, playerId: topPlayer.id })
  }
  if (banner?.playerId != null && stack?.some((route) => route.id === banner.playerId) === false) setBanner(null)
  const onOpened = useCallback(() => {
    clearPendingLink(storage)
    setLink(null)
    setBanner((current) => current && { ...current, isOpened: true })
  }, [storage])
  const onDismiss = useCallback(() => {
    clearPendingLink(storage)
    setLink(null)
    setBanner((current) => (current?.isOpened === true ? current : null))
  }, [storage])
  const onUnavailable = useCallback(() => {
    setBanner((current) => (current?.isOpened === true ? current : null))
  }, [])
  const isShown = link !== null && stack?.length === 1
  const isBannerShown =
    banner !== null && isPhone && (banner.isOpened ? banner.playerId !== null && shownId === banner.playerId : isShown)
  return {
    link,
    isShown,
    bannerHref: isBannerShown ? publicUrl(banner.link) : null,
    onOpened,
    onDismiss,
    onUnavailable,
  }
}
