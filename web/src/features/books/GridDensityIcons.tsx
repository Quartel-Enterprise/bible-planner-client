import type { SVGProps } from 'react'

// Why: each grid option draws its own density, and Lucide has no 4 by 4 grid.

/** Two squares by two. */
export function SpaciousGridIcon(props: SVGProps<SVGSVGElement>) {
  return (
    <svg viewBox="0 0 24 24" fill="currentColor" {...props}>
      <rect x="3" y="3" width="8" height="8" rx="2" />
      <rect x="13" y="3" width="8" height="8" rx="2" />
      <rect x="3" y="13" width="8" height="8" rx="2" />
      <rect x="13" y="13" width="8" height="8" rx="2" />
    </svg>
  )
}

/** Three squares by three. */
export function MediumGridIcon(props: SVGProps<SVGSVGElement>) {
  return (
    <svg viewBox="0 0 24 24" fill="currentColor" {...props}>
      <rect x="3" y="3" width="4.67" height="4.67" rx="1" />
      <rect x="9.67" y="3" width="4.67" height="4.67" rx="1" />
      <rect x="16.33" y="3" width="4.67" height="4.67" rx="1" />
      <rect x="3" y="9.67" width="4.67" height="4.67" rx="1" />
      <rect x="9.67" y="9.67" width="4.67" height="4.67" rx="1" />
      <rect x="16.33" y="9.67" width="4.67" height="4.67" rx="1" />
      <rect x="3" y="16.33" width="4.67" height="4.67" rx="1" />
      <rect x="9.67" y="16.33" width="4.67" height="4.67" rx="1" />
      <rect x="16.33" y="16.33" width="4.67" height="4.67" rx="1" />
    </svg>
  )
}

/** Four squares by four. */
export function DenseGridIcon(props: SVGProps<SVGSVGElement>) {
  return (
    <svg viewBox="0 0 24 24" fill="currentColor" {...props}>
      <rect x="3" y="3" width="3" height="3" rx="1" />
      <rect x="8" y="3" width="3" height="3" rx="1" />
      <rect x="13" y="3" width="3" height="3" rx="1" />
      <rect x="18" y="3" width="3" height="3" rx="1" />
      <rect x="3" y="8" width="3" height="3" rx="1" />
      <rect x="8" y="8" width="3" height="3" rx="1" />
      <rect x="13" y="8" width="3" height="3" rx="1" />
      <rect x="18" y="8" width="3" height="3" rx="1" />
      <rect x="3" y="13" width="3" height="3" rx="1" />
      <rect x="8" y="13" width="3" height="3" rx="1" />
      <rect x="13" y="13" width="3" height="3" rx="1" />
      <rect x="18" y="13" width="3" height="3" rx="1" />
      <rect x="3" y="18" width="3" height="3" rx="1" />
      <rect x="8" y="18" width="3" height="3" rx="1" />
      <rect x="13" y="18" width="3" height="3" rx="1" />
      <rect x="18" y="18" width="3" height="3" rx="1" />
    </svg>
  )
}
