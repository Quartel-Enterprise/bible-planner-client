import type { BookGridLayoutKey } from '@/i18n/messages'

/** The grids, from the largest cards to the smallest. */
export const gridLayoutKeys: readonly BookGridLayoutKey[] = ['grid', 'grid_medium', 'grid_dense']

export function isGridLayout(layout: string): layout is BookGridLayoutKey {
  return (gridLayoutKeys as readonly string[]).includes(layout)
}

/** The cards in a line while the books are narrow, as on a phone. */
export const narrowGridColumns: Record<BookGridLayoutKey, number> = { grid: 2, grid_medium: 3, grid_dense: 4 }

/** A fixed count of cards in a line while narrow; from about 600 of width, as many as fit at the density's size. */
export const gridClassNames: Record<BookGridLayoutKey, string> = {
  grid: 'grid-cols-2 gap-3 @books:grid-cols-[repeat(auto-fill,minmax(150px,1fr))]',
  grid_medium: 'grid-cols-3 gap-2 @books:grid-cols-[repeat(auto-fill,minmax(120px,1fr))]',
  grid_dense: 'grid-cols-4 gap-2 @books:grid-cols-[repeat(auto-fill,minmax(90px,1fr))]',
}
