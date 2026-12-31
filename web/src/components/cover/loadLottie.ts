import type { LottiePlayer } from 'lottie-web'

let loading: Promise<LottiePlayer> | null = null

/**
 * The player of the covers, downloaded when the first one shows, so a page without covers never carries it. A download
 * that failed is tried again by the next cover.
 */
export function loadLottie(): Promise<LottiePlayer> {
  loading ??= import('lottie-web/build/player/lottie_light').then(
    ({ default: player }) => player,
    (error: unknown) => {
      loading = null
      throw error
    },
  )
  return loading
}
