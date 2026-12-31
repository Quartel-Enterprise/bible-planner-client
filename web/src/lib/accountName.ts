import type { ProfileMessages } from '@/i18n/messages'

/** The account's name, or the no name string for an account without one or with a blank one. */
export function accountName(displayName: string | null | undefined, strings: ProfileMessages): string {
  return displayName?.trim() || strings.noName
}

/** Up to two initials of the name, empty without one (the avatar shows a person instead). */
export function initials(name: string | null | undefined): string {
  return (name ?? '')
    .trim()
    .split(/\s+/)
    .filter((word) => word.length > 0)
    .slice(0, 2)
    // Why: by code point, so a name that starts with an emoji doesn't show half of a surrogate pair.
    .map((word) => (Array.from(word)[0] ?? '').toUpperCase())
    .join('')
}
