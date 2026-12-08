import { clsx, type ClassValue } from 'clsx'
import { twMerge } from 'tailwind-merge'

export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs))
}

/** The hover of a list's row or card: the accent mixed into the card's own surface, which each item paints itself. */
export const itemHoverTint = 'hover:bg-[color-mix(in_srgb,var(--accent)_50%,var(--card))]'

/** The faint primary tint of the item open beside its list (a book, a series), over the card's own surface. */
export const itemOpenTint =
  'bg-[color-mix(in_srgb,var(--primary)_6%,var(--card))] hover:bg-[color-mix(in_srgb,var(--primary)_10%,var(--card))]'

/**
 * A button stretched over its whole row or card (its positioned ancestor), so the item opens through it while another
 * button stays apart above it, with the focus ring drawn inside the item, which clips it to its own corners.
 */
export const stretchedButton =
  'block w-full text-left outline-none after:absolute after:inset-0 focus-visible:after:ring-[3px] focus-visible:after:ring-ring/50 focus-visible:after:ring-inset'

/** The scroll behavior that respects the reader's reduced motion setting. */
export function scrollBehavior(): ScrollBehavior {
  return window.matchMedia('(prefers-reduced-motion: reduce)').matches ? 'auto' : 'smooth'
}
