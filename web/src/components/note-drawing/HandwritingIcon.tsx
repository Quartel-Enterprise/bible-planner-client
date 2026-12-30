import type { ComponentProps } from 'react'

/** A line of handwriting, drawn as Lucide's icons are: what tells a handwritten note from a typed one. */
export function HandwritingIcon(props: ComponentProps<'svg'>) {
  return (
    <svg
      viewBox="0 0 24 24"
      width="24"
      height="24"
      fill="none"
      stroke="currentColor"
      strokeWidth={2}
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden
      {...props}
    >
      <path d="M2 15c1.5-6 3.5-7 4.5-5s-.5 6 1 6 2-6 3.5-6 0 5.5 1.5 5.5 1.8-4 3-4 .5 3.5 2 3.5 1.5-2.5 4.5-3" />
    </svg>
  )
}
