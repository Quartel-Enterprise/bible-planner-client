import { createContext } from 'react'

/** The series the main screen shows beside the Episodes tab. */
export interface OpenSeries {
  readonly bookId: string
}

/** The open series, null while none is: the Episodes tab marks its row and closes it when another one is picked. */
export const OpenSeriesContext = createContext<OpenSeries | null>(null)
