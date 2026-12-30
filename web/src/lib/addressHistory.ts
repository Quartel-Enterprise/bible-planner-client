/** The part of window.history a page's address is cleaned with, once what it carried was read. */
export interface AddressHistory {
  readonly state: unknown
  replaceState(state: unknown, unused: string, url: string): void
}
