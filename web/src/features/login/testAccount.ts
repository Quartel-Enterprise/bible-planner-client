import type { AddressHistory } from '@/features/episode-link/link'

const PARAMETER = 'test_account'

/**
 * Takes the test account out of the page's address (?test_account=pro), once, before the app starts: the dev server
 * opens signed in to it, with no click (docs/getting-started.md), and the address loses the parameter, so a reload
 * after a sign-out doesn't sign in again. The name is no secret, and whether it names an account is the shared
 * SignInToTestAccountAtLaunch's to say. Returns null when the address names none.
 */
export function takeTestAccount(
  location: Pick<Location, 'pathname' | 'search' | 'hash'>,
  history: AddressHistory,
): string | null {
  const params = new URLSearchParams(location.search)
  const account = params.get(PARAMETER)
  if (account === null) return null
  params.delete(PARAMETER)
  const query = params.toString()
  history.replaceState(history.state, '', `${location.pathname}${query === '' ? '' : `?${query}`}${location.hash}`)
  return account
}
