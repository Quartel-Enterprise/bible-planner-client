import type { RenderSeriesCover } from './EpisodeArt'
import { EpisodeSeriesCover } from './EpisodeSeriesCover'

/** The moving cover of a series that shows alone, on its page or on its card. */
export const renderSeriesCover: RenderSeriesCover = (bookId) => <EpisodeSeriesCover bookId={bookId} />
