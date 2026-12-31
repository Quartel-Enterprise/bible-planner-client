import { act, fireEvent, render } from '@testing-library/react'
import type { ReactElement } from 'react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

import { loadLottie } from '@/components/cover/loadLottie'
import type { DrawableCover } from '@/components/cover/model'
import { useCoverFiles } from '@/components/cover/useCoverFiles'
import { BookEpisodesCard } from './BookEpisodesCard'
import { EpisodesContent } from './EpisodesContent'
import { EpisodeSeriesContent } from './EpisodeSeriesContent'
import { renderSeriesCover } from './renderSeriesCover'
import {
  aBook,
  anEpisodesState,
  aSectionState,
  aSeries,
  aSeriesState,
  fakeEpisodesEvents,
  fakeSectionEvents,
  fakeSeriesEvents,
  titles,
} from './testData'

vi.mock('@/components/cover/loadLottie', () => ({ loadLottie: vi.fn() }))
vi.mock('@/components/cover/useCoverFiles', () => ({ useCoverFiles: vi.fn() }))

const coverUrl = 'https://media.example/podcasts/genesis/v1/cover.webp'
/** An invented file: the player is a fake, and only its shape is read. */
const files: DrawableCover = { coloredJson: JSON.stringify({ ip: 0, op: 240, layers: [] }), greyJson: null }
const drawing = 'cover-drawing'

interface CoverOptions {
  areCoverAnimationsEnabled: boolean
  coverUrl: string | null
}

const tabWith = ({ areCoverAnimationsEnabled, ...book }: CoverOptions) => (
  <EpisodesContent
    state={anEpisodesState({
      areCoverAnimationsEnabled,
      continueListening: null,
      groups: [{ key: 'pentateuch', books: [aBook(book)] }],
    })}
    titles={titles}
    events={fakeEpisodesEvents()}
    openSeries={null}
    renderCover={renderSeriesCover}
  />
)

/** The places a series' cover shows, each with one series to draw. */
const places: [string, (options: CoverOptions) => ReactElement][] = [
  ['the Episodes tab', tabWith],
  [
    'the Episodes tab in an order',
    ({ areCoverAnimationsEnabled, ...book }) => (
      <EpisodesContent
        state={anEpisodesState({
          areCoverAnimationsEnabled,
          continueListening: null,
          groups: [],
          sortedBooks: [aBook(book)],
        })}
        titles={titles}
        events={fakeEpisodesEvents()}
        openSeries={null}
        renderCover={renderSeriesCover}
      />
    ),
  ],
  [
    "the series' page",
    (options) => (
      <EpisodeSeriesContent
        state={aSeriesState(aSeries(options))}
        bookName="Genesis"
        isPanel
        events={fakeSeriesEvents()}
        renderCover={renderSeriesCover}
      />
    ),
  ],
  [
    "the card on the book's page",
    (options) => (
      <BookEpisodesCard state={aSectionState(options)} events={fakeSectionEvents()} renderCover={renderSeriesCover} />
    ),
  ],
]

/** Draws a place, and lets the player load, which is a promise. */
async function show(element: ReactElement) {
  const view = render(element)
  await act(async () => {
    await Promise.resolve()
  })
  return view
}

const pictureOf = (container: HTMLElement) => container.querySelector(`img[src="${coverUrl}"]`)
const drawingOf = (container: HTMLElement) => container.querySelector(`[data-testid="${drawing}"]`)

describe("a series' cover", () => {
  beforeEach(() => {
    vi.mocked(useCoverFiles).mockReset().mockReturnValue(files)
    vi.mocked(loadLottie)
      .mockReset()
      .mockResolvedValue({
        loadAnimation: ({ container }: { container: HTMLElement }) => {
          const element = document.createElement('i')
          element.dataset.testid = drawing
          container.append(element)
          return {
            goToAndStop: vi.fn(),
            destroy: () => {
              element.remove()
            },
          }
        },
      } as never)
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  describe.each(places)('in %s', (_, placeWith) => {
    it('moves over its picture', async () => {
      const { container } = await show(placeWith({ areCoverAnimationsEnabled: true, coverUrl }))

      expect(vi.mocked(useCoverFiles)).toHaveBeenCalledWith('GEN', 'SERIES')
      expect(drawingOf(container)).not.toBeNull()
      expect(pictureOf(container)).not.toBeNull()
    })

    it('is the picture alone, asking for nothing, while covers may not move', async () => {
      const { container } = await show(placeWith({ areCoverAnimationsEnabled: false, coverUrl }))

      expect(vi.mocked(useCoverFiles)).not.toHaveBeenCalled()
      expect(vi.mocked(loadLottie)).not.toHaveBeenCalled()
      expect(pictureOf(container)).not.toBeNull()
    })

    it('has no cover to move without a picture', async () => {
      await show(placeWith({ areCoverAnimationsEnabled: true, coverUrl: null }))

      expect(vi.mocked(useCoverFiles)).not.toHaveBeenCalled()
    })
  })

  const movingTab = tabWith({ areCoverAnimationsEnabled: true, coverUrl })

  it('is the picture alone, asking for nothing, when the system asks for less motion', async () => {
    vi.spyOn(window, 'matchMedia').mockImplementation(
      (media) =>
        ({
          matches: media === '(prefers-reduced-motion: reduce)',
          media,
          addEventListener: vi.fn(),
          removeEventListener: vi.fn(),
        }) as never,
    )
    const { container } = await show(movingTab)

    expect(vi.mocked(useCoverFiles)).not.toHaveBeenCalled()
    expect(vi.mocked(loadLottie)).not.toHaveBeenCalled()
    expect(pictureOf(container)).not.toBeNull()
  })

  it.each([
    ['while the device is looked at', undefined],
    ['when there are no files', null],
  ])('is the picture, without the player, %s', async (_, none) => {
    vi.mocked(useCoverFiles).mockReturnValue(none)
    const { container } = await show(movingTab)

    expect(vi.mocked(loadLottie)).not.toHaveBeenCalled()
    expect(pictureOf(container)).not.toBeNull()
  })

  it('is the picture when the player does not download', async () => {
    vi.spyOn(console, 'warn').mockImplementation(() => undefined)
    vi.mocked(loadLottie).mockRejectedValue(new Error('offline'))
    const { container } = await show(movingTab)
    const picture = pictureOf(container)
    if (picture) fireEvent.load(picture)

    expect(drawingOf(container)).toBeNull()
    expect(picture?.classList).not.toContain('invisible')
  })

  it('moves where its picture does not load', async () => {
    const { container } = await show(movingTab)
    const picture = pictureOf(container)
    if (picture) fireEvent.error(picture)

    expect(drawingOf(container)).not.toBeNull()
  })

  it('goes back to the picture when the covers are told to stop', async () => {
    const { container, rerender } = await show(movingTab)
    rerender(tabWith({ areCoverAnimationsEnabled: false, coverUrl }))

    expect(drawingOf(container)).toBeNull()
    expect(pictureOf(container)).not.toBeNull()
  })

  it('stays out of a series that is coming soon', async () => {
    await show(
      <EpisodesContent
        state={anEpisodesState({
          areCoverAnimationsEnabled: true,
          continueListening: null,
          groups: [{ key: 'pentateuch', books: [aBook({ isComingSoon: true, coverUrl })] }],
        })}
        titles={titles}
        events={fakeEpisodesEvents()}
        openSeries={null}
        renderCover={renderSeriesCover}
      />,
    )

    expect(vi.mocked(useCoverFiles)).not.toHaveBeenCalled()
  })
})
