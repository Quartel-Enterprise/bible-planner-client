import { createLucideIcon } from 'lucide-react'

// Why: lucide has no calendar with a pencil, the icon the other UIs show for the plan start date.
export const CalendarEditIcon = createLucideIcon('calendar-edit', [
  ['path', { d: 'M8 2v3', key: 'ring-left' }],
  ['path', { d: 'M16 2v3', key: 'ring-right' }],
  ['path', { d: 'M21 10V5a2 2 0 0 0-2-2H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h4', key: 'page' }],
  ['path', { d: 'M3 9h18', key: 'header' }],
  ['path', { d: 'M18.4 13a2.12 2.12 0 0 1 3 3L16 21.4l-4 1 1-4z', key: 'pencil' }],
])
