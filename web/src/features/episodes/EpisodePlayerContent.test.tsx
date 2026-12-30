import { act, fireEvent, render, screen, within } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'

import { ScreenVisibilityContext } from '@/navigation/screenVisibility'
import { EpisodePlayerContent } from './EpisodePlayerContent'
import type { EpisodePlayer, EpisodePlayerState } from './model'
import { aNext, anElement, aPlayer, aPlayerState, aRow, aScene, fakePlayerEvents } from './testData'

function renderPlayer(state: EpisodePlayerState | null) {
  const events = fakePlayerEvents()
  const view = render(<EpisodePlayerContent state={state} events={events} />)
  return { events, view }
}

function renderLoaded(overrides: Partial<EpisodePlayer> = {}) {
  return renderPlayer(aPlayerState(aPlayer(overrides))).events
}

describe('EpisodePlayerContent', () => {
  afterEach(() => {
    Reflect.deleteProperty(document, 'fullscreenElement')
    Reflect.deleteProperty(document, 'exitFullscreen')
  })

  it('tells the mini player it is the screen on top, from its loading state on', () => {
    const { events } = renderPlayer(null)

    expect(events.handleShownChange.mock.calls).toEqual([[true]])
  })

  it('tells the mini player once another screen covers it', () => {
    const events = fakePlayerEvents()
    const state = aPlayerState(aPlayer())
    const view = render(
      <ScreenVisibilityContext value={true}>
        <EpisodePlayerContent state={state} events={events} />
      </ScreenVisibilityContext>,
    )

    view.rerender(
      <ScreenVisibilityContext value={false}>
        <EpisodePlayerContent state={state} events={events} />
      </ScreenVisibilityContext>,
    )

    expect(events.handleShownChange.mock.calls).toEqual([[true], [false]])
  })

  it('tells the player when the tab is hidden and shown again, without pausing it', () => {
    const { events } = renderPlayer(aPlayerState(aPlayer()))
    const setHidden = (isHidden: boolean) => {
      Object.defineProperty(document, 'hidden', { configurable: true, value: isHidden })
      act(() => {
        document.dispatchEvent(new Event('visibilitychange'))
      })
    }

    setHidden(true)
    setHidden(false)
    Reflect.deleteProperty(document, 'hidden')

    expect(events.handleVisibleChange.mock.calls).toEqual([[true], [false], [true]])
    expect(events.handlePlayPauseClick).not.toHaveBeenCalled()
  })

  it('shows that the episode loads before the first state', () => {
    renderPlayer(null)

    expect(screen.getByRole('status').textContent).toBe('Loading episode…')
  })

  it('offers to play a stopped episode again', () => {
    const { events } = renderPlayer({
      status: 'stopped',
      stopped: { bookName: 'Genesis', episodeNumber: 3, title: null },
      player: null,
    })

    expect(screen.getByRole('navigation', { name: 'You are here' }).textContent).toContain('Genesis')
    expect(screen.getByRole('heading', { level: 2 }).textContent).toBe('Episode 3')
    expect(screen.getByText("This episode isn't playing right now.")).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: 'Play' }))

    expect(events.handleRetryClick).toHaveBeenCalledOnce()
  })

  it('minimizes the player once, however often its button is clicked', () => {
    const events = renderLoaded()

    const close = screen.getByRole('button', { name: 'Minimize player' })
    fireEvent.click(close)
    fireEvent.click(close)

    expect(events.handleCloseClick).toHaveBeenCalledOnce()
  })

  it('draws the video with its heading, the position and the controls', () => {
    const events = renderLoaded({ subtitle: { text: 'Where are we today?', speakerName: 'Leo' }, speakerName: 'Leo' })

    expect(screen.getByRole('heading', { level: 1, name: 'The fall' })).toBeTruthy()
    expect(screen.getByText('Genesis 3 · Episode 3 of 12 · 10 min')).toBeTruthy()
    expect(screen.getByText('Leo', { selector: 'span' })).toBeTruthy()
    expect(screen.queryByText('Leo speaking', { selector: '[aria-hidden]' })).toBeNull()
    expect(screen.getByText('Where are we today?').textContent).toBe('Leo: Where are we today?')
    expect(screen.getByRole('slider', { name: 'Position' }).getAttribute('aria-valuetext')).toBe('1:05, 8:55 left')
    expect(screen.queryByRole('region', { name: 'Transcript' })).toBeNull()

    fireEvent.click(screen.getByRole('button', { name: 'Pause' }))
    fireEvent.click(screen.getByRole('button', { name: 'Previous episode' }))
    fireEvent.click(screen.getByRole('button', { name: 'Next episode' }))

    expect(events.handlePlayPauseClick).toHaveBeenCalledOnce()
    expect(events.handlePreviousEpisodeClick).toHaveBeenCalledOnce()
    expect(events.handleNextEpisodeClick).toHaveBeenCalledOnce()
  })

  it('greys out the previous episode on the series first one and the next one on its last', () => {
    renderLoaded({ hasPreviousEpisode: false, nextEpisode: null })

    expect(screen.getByRole('button', { name: 'Previous episode' }).hasAttribute('disabled')).toBe(true)
    expect(screen.getByRole('button', { name: 'Next episode' }).hasAttribute('disabled')).toBe(true)
  })

  it('turns autoplay off from the switch over the video and says so', () => {
    const events = renderLoaded({ isAutoPlayNextEnabled: true })

    fireEvent.click(screen.getByRole('switch', { name: 'Autoplay' }))

    expect(events.handleAutoPlayNextToggle).toHaveBeenCalledWith(false)
    expect(screen.getByRole('status').textContent).toBe('Autoplay is off')
  })

  it('seeks to where the slider is let go', () => {
    const events = renderLoaded()

    const slider = screen.getByRole('slider', { name: 'Position' })
    fireEvent.change(slider, { target: { value: '300' } })

    expect(events.handleSeek).toHaveBeenCalledWith(300)
  })

  it('keys a scene by its picture without the grant, so a renewed grant keeps the image it loaded', () => {
    const { view } = renderPlayer(aPlayerState())
    const image = view.container.querySelector('img')
    if (!image) throw new Error('No scene image')
    fireEvent.load(image)

    view.rerender(
      <EpisodePlayerContent
        state={aPlayerState(aPlayer({ frame: { scenes: [aScene({ imageUrl: 'https://cdn.example/scenes/garden.jpg?grant=second' })], elements: [] } }))}
        events={fakePlayerEvents()}
      />,
    )

    expect(view.container.querySelector('img')).toBe(image)
    expect(image.getAttribute('src')).toBe('https://cdn.example/scenes/garden.jpg?grant=first')
  })

  it('tries a picture that failed to load again with its renewed grant', () => {
    const scene = aScene({ imageUrl: 'https://cdn.example/scenes/ark.jpg?grant=first', imageCacheKey: 'https://cdn.example/scenes/ark.jpg' })
    const { view } = renderPlayer(aPlayerState(aPlayer({ frame: { scenes: [scene], elements: [] } })))
    const image = view.container.querySelector('img')
    if (!image) throw new Error('No scene image')
    fireEvent.error(image)

    view.rerender(
      <EpisodePlayerContent
        state={aPlayerState(aPlayer({ frame: { scenes: [{ ...scene, imageUrl: 'https://cdn.example/scenes/ark.jpg?grant=second' }], elements: [] } }))}
        events={fakePlayerEvents()}
      />,
    )

    expect(image.getAttribute('src')).toBe('https://cdn.example/scenes/ark.jpg?grant=second')
  })

  it('falls back to the current grant when a remembered picture no longer loads', () => {
    const scene = aScene({ imageUrl: 'https://cdn.example/scenes/tower.jpg?grant=first', imageCacheKey: 'https://cdn.example/scenes/tower.jpg' })
    const first = renderPlayer(aPlayerState(aPlayer({ frame: { scenes: [scene], elements: [] } })))
    const loaded = first.view.container.querySelector('img')
    if (!loaded) throw new Error('No scene image')
    fireEvent.load(loaded)
    first.view.unmount()

    const renewed = { ...scene, imageUrl: 'https://cdn.example/scenes/tower.jpg?grant=second' }
    const { view } = renderPlayer(aPlayerState(aPlayer({ frame: { scenes: [renewed], elements: [] } })))
    const image = view.container.querySelector('img')
    if (!image) throw new Error('No scene image')
    expect(image.getAttribute('src')).toBe('https://cdn.example/scenes/tower.jpg?grant=first')
    fireEvent.error(image)

    expect(image.getAttribute('src')).toBe('https://cdn.example/scenes/tower.jpg?grant=second')
    fireEvent.load(image)
    expect(image.className).toContain('opacity-100')
  })

  it("draws the timeline's elements over the scene, and opens a reference in the reader", () => {
    const events = renderLoaded({
      frame: {
        scenes: [aScene()],
        elements: [
          anElement({ kind: 'title', kicker: 'Part one', title: 'In the beginning', reference: 'Genesis 1:1' }),
          anElement({ kind: 'quote', fromSeconds: 1, text: 'Let there be light', reference: null }),
          anElement({
            kind: 'list',
            fromSeconds: 2,
            heading: 'The days',
            items: [{ text: 'Light', caption: 'Day one' }],
          }),
          anElement({
            kind: 'grid',
            fromSeconds: 3,
            rows: [{ label: 'Day', cells: [{ kicker: null, text: 'One' }, { kicker: 'Sky', text: 'Two' }] }],
            highlightedColumns: [1],
          }),
          anElement({ kind: 'end_card', fromSeconds: 4, title: 'Thanks for listening', subtitle: 'See you next time' }),
        ],
      },
    })

    expect(screen.getByText('Part one')).toBeTruthy()
    expect(screen.getByText('In the beginning')).toBeTruthy()
    expect(screen.getByText('“Let there be light”')).toBeTruthy()
    expect(screen.getByText('The days')).toBeTruthy()
    expect(screen.getByText('Day one')).toBeTruthy()
    expect(screen.getByRole('rowheader', { name: 'Day' })).toBeTruthy()
    expect(screen.getByText('Two').closest('td')?.className).toContain('bg-white/16')
    expect(screen.getByText('One').closest('td')?.className).not.toContain('bg-white/16')
    expect(screen.getByText('See you next time')).toBeTruthy()

    fireEvent.click(screen.getByRole('button', { name: 'Open Genesis 1:1 in the reader' }))

    expect(events.handleReferenceClick).toHaveBeenCalledWith('Genesis 1:1')
  })

  it('shows the cover instead of the scenes with audio only on, keeping the controls', () => {
    const { view } = renderPlayer(
      aPlayerState(aPlayer({ isAudioOnly: true, episodes: [aRow({ number: 3, thumbnailUrl: 'https://cdn.example/3.webp' })] })),
    )

    expect(screen.getByText('Audio only')).toBeTruthy()
    expect(view.container.querySelector('img[src="https://cdn.example/3.webp"]')).not.toBeNull()
    expect(view.container.querySelector('img[src*="scenes"]')).toBeNull()
    expect(screen.getByRole('button', { name: 'Pause' })).toBeTruthy()
  })

  it('shows the open transcript in place of the series, marks the line being spoken and jumps to a clicked one', () => {
    const events = renderLoaded({ isTranscriptOpen: true })

    const transcript = screen.getByRole('region', { name: 'Transcript' })
    expect(within(transcript).getByText('Select a line to jump to it')).toBeTruthy()
    const current = within(transcript).getByRole('button', { current: true })
    expect(current.textContent).toContain('Where are we today?')
    expect(current.textContent).toContain('0:12')
    fireEvent.click(within(transcript).getByRole('button', { name: /In the garden/ }))

    expect(events.handleTranscriptLineClick).toHaveBeenCalledWith(3)
    fireEvent.click(screen.getByRole('button', { name: 'Close transcript' }))
    expect(events.handleTranscriptClose).toHaveBeenCalledOnce()
  })

  it('opens "In this episode", marks the part playing and jumps to a clicked one', () => {
    const events = renderLoaded()

    fireEvent.click(screen.getByRole('button', { name: 'In this episode' }))

    expect(events.handleTimelinePartsToggle).toHaveBeenCalledWith(true)
    const current = screen.getByRole('button', { current: true, name: /The garden/ })
    expect(current.textContent).toContain('0:12')
    expect(current.textContent).toContain('Playing now')
    fireEvent.click(screen.getByRole('button', { name: /What it means today/ }))
    expect(events.handleTimelinePartClick).toHaveBeenCalledWith(3)
  })

  it('leaves "In this episode" out for an episode whose file names no parts', () => {
    renderLoaded({ timelineParts: [], currentTimelinePartIndex: null })

    expect(screen.queryByRole('button', { name: 'In this episode' })).toBeNull()
  })

  it('says a failure without a connection and retries it', () => {
    const events = renderLoaded({ status: 'failed', failure: 'no_connection' })

    const alert = screen.getByRole('alert')
    expect(within(alert).getByText('No connection')).toBeTruthy()
    expect(within(alert).getByText('Connect to the internet to listen to this episode.')).toBeTruthy()
    expect(screen.getByRole<HTMLInputElement>('slider', { name: 'Position' }).disabled).toBe(true)
    fireEvent.click(within(alert).getByRole('button', { name: 'Try again' }))

    expect(events.handleRetryClick).toHaveBeenCalledOnce()
  })

  it('says any other failure in its place in podcast mode', () => {
    renderLoaded({ status: 'failed', failure: 'unavailable', isAudioOnly: true })

    expect(within(screen.getByRole('alert')).getByText("Couldn't load this episode")).toBeTruthy()
    expect(screen.queryByRole('region', { name: 'Transcript' })).toBeNull()
  })

  it('counts down to the next episode at the end, which plays now or is cancelled', () => {
    const events = renderLoaded({ status: 'ended', countdownSeconds: 5 })

    expect(screen.getByText('Episode 4 · starts in 5 s')).toBeTruthy()
    expect(screen.getByText('Next: The flood')).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: 'Listen now' }))
    fireEvent.click(screen.getByRole('button', { name: 'Cancel' }))

    expect(events.handleNextEpisodeClick).toHaveBeenCalledOnce()
    expect(events.handleCountdownCancelClick).toHaveBeenCalledOnce()
  })

  it('offers Pro for a locked next episode at the end, or listening again', () => {
    const events = renderLoaded({ status: 'ended', nextEpisode: aNext({ isLocked: true }) })

    expect(screen.getByText('Episode 4 · Pro')).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: 'See Pro' }))
    fireEvent.click(screen.getByRole('button', { name: 'Listen again' }))

    expect(events.handleNextEpisodeClick).toHaveBeenCalledOnce()
    expect(events.handleReplayClick).toHaveBeenCalledOnce()
  })

  it('only offers listening again at the end of the last episode', () => {
    const events = renderLoaded({ status: 'ended', nextEpisode: null })

    expect(screen.getByText('Episode finished')).toBeTruthy()
    expect(screen.queryByRole('heading', { name: 'Up next' })).toBeNull()
    fireEvent.click(screen.getByRole('button', { name: 'Listen again' }))

    expect(events.handleReplayClick).toHaveBeenCalledOnce()
  })

  it('lists the series under the details, the episode on screen marked, and plays a row where it is', () => {
    const events = renderLoaded({
      episodes: [
        aRow({ number: 2, title: 'The garden', isFinished: true, firstChapter: 2, lastChapter: 2 }),
        aRow({ number: 3, title: 'The fall', firstChapter: 3, lastChapter: 3, playback: 'playing' }),
        aRow({ number: 4, title: 'The flood', isLocked: true, firstChapter: 6, lastChapter: 9 }),
      ],
    })

    const series = screen.getByRole('region', { name: 'Episodes of Genesis' })
    expect(within(series).getByText('2 / 12 completed')).toBeTruthy()
    const current = within(series).getByRole('button', { current: true })
    expect(current.textContent).toContain('Playing')
    expect(current.textContent).toContain('3. The fall')
    expect(within(series).getByRole('button', { name: /4\. The flood/ }).textContent).toContain('Genesis 6–9')
    fireEvent.click(within(series).getByRole('button', { name: /2\. The garden/ }))

    expect(events.handleEpisodeRowClick).toHaveBeenCalledWith(2)
  })

  it('says how long each episode of the series is once, after its passage or the introduction', () => {
    renderLoaded({
      episodes: [
        // The number alone makes it the introduction, whatever it covers.
        aRow({ number: 0, title: 'Before we begin', firstChapter: 1, lastChapter: 1, durationMinutes: 4 }),
        aRow({ number: 2, title: 'The fall', firstChapter: 3, lastChapter: 5, durationMinutes: 15 }),
      ],
    })

    const textOf = (name: RegExp) => screen.getByRole('button', { name }).textContent
    expect(textOf(/Before we begin/)).toMatch(/Introduction · 4 min$/)
    expect(textOf(/The fall/)).toMatch(/Genesis 3–5 · 15 min$/)
    expect(textOf(/The fall/).match(/min/g)).toHaveLength(1)
  })

  it('opens the transcript and marks the episode as completed, or not, from the actions under the title', () => {
    const events = renderLoaded()
    fireEvent.click(screen.getByRole('button', { name: 'Transcript' }))
    fireEvent.click(screen.getByRole('button', { name: 'Mark as completed' }))
    expect(events.handleTranscriptOpen).toHaveBeenCalledOnce()
    expect(events.handleFinishedToggle).toHaveBeenCalledWith(3, true)
  })

  it('offers to mark a completed episode as not completed', () => {
    const events = renderLoaded({ isFinished: true })

    fireEvent.click(screen.getByRole('button', { name: 'Mark as not completed' }))

    expect(events.handleFinishedToggle).toHaveBeenCalledWith(3, false)
  })

  it('sends the thumb tapped, with neither pressed before a vote', () => {
    const events = renderLoaded()

    expect(screen.getByRole('button', { name: 'Like' }).getAttribute('aria-pressed')).toBe('false')
    expect(screen.getByRole('button', { name: 'Dislike' }).getAttribute('aria-pressed')).toBe('false')
    fireEvent.click(screen.getByRole('button', { name: 'Dislike' }))

    expect(events.handleVoteClick).toHaveBeenCalledWith('dislike')
  })

  it('presses the thumb of the vote, and sends it again to clear it', () => {
    const events = renderLoaded({ vote: 'like' })

    expect(screen.getByRole('button', { name: 'Like' }).getAttribute('aria-pressed')).toBe('true')
    expect(screen.getByRole('button', { name: 'Dislike' }).getAttribute('aria-pressed')).toBe('false')
    fireEvent.click(screen.getByRole('button', { name: 'Like' }))

    expect(events.handleVoteClick).toHaveBeenCalledWith('like')
  })

  it('turns the subtitles on and off and opens the settings from the stage', () => {
    const events = renderLoaded()

    fireEvent.click(screen.getByRole('button', { name: 'Subtitles: on' }))
    fireEvent.click(screen.getByRole('button', { name: 'Player settings' }))

    expect(events.handleSubtitlesToggle).toHaveBeenCalledWith(false)
    expect(events.handleSheetOpen).toHaveBeenCalledWith('settings')
  })

  it('lists the settings, opening each choice and turning the rest on and off in place', () => {
    const events = renderLoaded({ openSheet: 'settings', speed: 1.25, sleepTimerRemainingSeconds: 754 })

    const dialog = screen.getByRole('dialog', { name: 'Player settings' })
    fireEvent.click(within(dialog).getByRole('button', { name: /Speed/ }))
    fireEvent.click(within(dialog).getByRole('button', { name: /Audio language/ }))
    fireEvent.click(within(dialog).getByRole('button', { name: /Sleep timer/ }))
    fireEvent.click(within(dialog).getByRole('switch', { name: 'Subtitles' }))
    fireEvent.click(within(dialog).getByRole('switch', { name: 'Show who is speaking' }))
    fireEvent.click(within(dialog).getByRole('switch', { name: 'Audio only' }))

    expect(within(dialog).getByRole('button', { name: /Speed/ }).textContent).toContain('1.25×')
    expect(within(dialog).getByRole('button', { name: /Sleep timer/ }).textContent).toContain('12:34')
    expect(events.handleSheetOpen.mock.calls.map(([sheet]) => sheet)).toEqual(['speed', 'audio_language', 'sleep_timer'])
    expect(events.handleSubtitlesToggle).toHaveBeenCalledWith(false)
    expect(events.handleSpeakerNameToggle).toHaveBeenCalledWith(true)
    expect(events.handleAudioOnlyToggle).toHaveBeenCalledWith(true)
    expect(within(dialog).queryByRole('switch', { name: 'Autoplay' })).toBeNull()
  })

  it('changes the speed from its panel by a suggestion, a step or the slider, and closes it with Escape', () => {
    const events = renderLoaded({ openSheet: 'speed', speed: 1, speedSlower: 0.95, speedFaster: 1.05 })

    const dialog = screen.getByRole('dialog', { name: 'Speed' })
    expect(within(dialog).getByText('1.00×')).toBeTruthy()
    expect(within(dialog).getByRole('radio', { name: '1.0×, normal' }).getAttribute('aria-checked')).toBe('true')
    fireEvent.click(within(dialog).getByRole('radio', { name: '1.5×' }))
    fireEvent.click(within(dialog).getByRole('button', { name: 'Faster' }))
    fireEvent.click(within(dialog).getByRole('button', { name: 'Slower' }))
    const slider = within(dialog).getByRole('slider', { name: 'Speed' })
    fireEvent.change(slider, { target: { value: '1.35' } })
    expect(within(dialog).getByText('1.35×')).toBeTruthy()
    fireEvent.keyDown(dialog, { key: 'Escape' })

    expect(events.handleSpeedChange.mock.calls).toEqual([
      [1.5, 'preset'],
      [1.05, 'step'],
      [0.95, 'step'],
      [1.35, 'slider'],
    ])
    expect(events.handleSheetDismiss).toHaveBeenCalled()
  })

  it('turns off the step that would leave the speed range', () => {
    renderLoaded({ openSheet: 'speed', speed: 2, speedSlower: 1.95, speedFaster: null })

    const dialog = screen.getByRole('dialog', { name: 'Speed' })
    expect(within(dialog).getByRole('button', { name: 'Faster' }).hasAttribute('disabled')).toBe(true)
    expect(within(dialog).getByRole('button', { name: 'Slower' }).hasAttribute('disabled')).toBe(false)
  })

  it('shows the speed it is back at after a drag, not the speed that drag sent', () => {
    const { events, view } = renderPlayer(aPlayerState(aPlayer({ openSheet: 'speed', speed: 1 })))
    fireEvent.change(screen.getByRole('slider', { name: 'Speed' }), { target: { value: '1.35' } })

    view.rerender(<EpisodePlayerContent state={aPlayerState(aPlayer({ openSheet: 'speed', speed: 1.35 }))} events={events} />)
    view.rerender(<EpisodePlayerContent state={aPlayerState(aPlayer({ openSheet: 'speed', speed: 1 }))} events={events} />)

    const dialog = screen.getByRole('dialog', { name: 'Speed' })
    expect(within(dialog).getByText('1.00×')).toBeTruthy()
    expect(within(dialog).getByRole('radio', { name: '1.0×, normal' }).getAttribute('aria-checked')).toBe('true')
  })

  it('picks the audio language in its sheet', () => {
    const events = renderLoaded({ openSheet: 'audio_language' })

    const dialog = screen.getByRole('dialog', { name: 'Audio language' })
    expect(within(dialog).getByText('When you switch, the episode continues at the same line.')).toBeTruthy()
    fireEvent.click(within(dialog).getByRole('option', { name: 'Portuguese (Brazil)' }))

    expect(events.handleLanguageClick).toHaveBeenCalledWith('pt-BR')
  })

  it('picks a sleep timer, the end of the episode included, and says how long is left', () => {
    const events = renderLoaded({ openSheet: 'sleep_timer', sleepTimerOption: 'fifteen_minutes', sleepTimerRemainingSeconds: 90 })

    const dialog = screen.getByRole('dialog', { name: 'Sleep timer' })
    expect(within(dialog).getByText('1:30 left')).toBeTruthy()
    fireEvent.click(within(dialog).getByRole('option', { name: 'End of episode' }))

    expect(events.handleSleepTimerClick).toHaveBeenCalledWith('end_of_chapter')
  })

  it('turns the subtitles and the speaker names on and off in the settings', () => {
    const events = renderLoaded({ openSheet: 'settings' })

    const dialog = screen.getByRole('dialog', { name: 'Player settings' })
    fireEvent.click(within(dialog).getByRole('switch', { name: 'Subtitles' }))
    fireEvent.click(within(dialog).getByRole('switch', { name: 'Show who is speaking' }))

    expect(events.handleSubtitlesToggle).toHaveBeenCalledWith(false)
    expect(events.handleSpeakerNameToggle).toHaveBeenCalledWith(true)
  })

  it('sends the dismiss when Escape closes a sheet', () => {
    const events = renderLoaded({ openSheet: 'settings' })

    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' })

    expect(events.handleSheetDismiss).toHaveBeenCalled()
  })

  it('plays or pauses with Space and skips 5 seconds with the arrows', () => {
    const events = renderLoaded()

    fireEvent.keyDown(document.body, { key: ' ' })
    fireEvent.keyDown(document.body, { key: 'ArrowLeft' })
    fireEvent.keyDown(document.body, { key: 'ArrowRight' })

    expect(events.handleShortcutPress.mock.calls).toEqual([
      ['play_pause', false],
      ['skip_backward_short', false],
      ['skip_forward_short', false],
    ])
  })

  it('leaves the keys to the slider, and to an open sheet', () => {
    const { events, view } = renderPlayer(aPlayerState())
    fireEvent.keyDown(screen.getByRole('slider', { name: 'Position' }), { key: 'ArrowRight' })
    expect(events.handleShortcutPress).not.toHaveBeenCalled()

    view.rerender(<EpisodePlayerContent state={aPlayerState(aPlayer({ openSheet: 'speed' }))} events={events} />)
    fireEvent.keyDown(document.body, { key: ' ' })

    expect(events.handleShortcutPress).not.toHaveBeenCalled()
  })

  it('scrolls the transcript to the line before the spoken one, by its offset within the list', () => {
    const { events, view } = renderPlayer(aPlayerState(aPlayer({ isTranscriptOpen: true, currentLineNumber: 1 })))
    const list = within(screen.getByRole('region', { name: 'Transcript' })).getByRole('list')
    Object.defineProperty(list, 'offsetTop', { value: 300 })
    const scrollTo = vi.fn()
    list.scrollTo = scrollTo
    const previous = list.querySelector('[data-line="2"]')
    if (!previous) throw new Error('No line 2')
    Object.defineProperty(previous, 'offsetTop', { value: 80 })

    view.rerender(<EpisodePlayerContent state={aPlayerState(aPlayer({ isTranscriptOpen: true, currentLineNumber: 3 }))} events={events} />)

    expect(scrollTo).toHaveBeenLastCalledWith({ top: 80, behavior: 'smooth' })
  })

  it('leaves the arrows alone while the episode loads or after a failure, as its skip buttons are', () => {
    const events = renderLoaded({ status: 'loading' })

    fireEvent.keyDown(document.body, { key: 'ArrowLeft' })
    fireEvent.keyDown(document.body, { key: 'ArrowRight' })

    expect(events.handleShortcutPress).not.toHaveBeenCalled()
  })

  it('leaves the keys to a dialog route open over the player', () => {
    const events = renderLoaded()
    const dialog = document.createElement('div')
    dialog.setAttribute('role', 'alertdialog')
    document.body.append(dialog)

    fireEvent.keyDown(document.body, { key: ' ' })
    dialog.remove()

    expect(events.handleShortcutPress).not.toHaveBeenCalled()
  })

  it('leaves the full screen before a reference opens the reader, or the next episode its paywall', () => {
    const exitFullscreen = vi.fn(() => Promise.resolve())
    Object.defineProperty(document, 'fullscreenElement', { value: document.body, configurable: true })
    Object.defineProperty(document, 'exitFullscreen', { value: exitFullscreen, configurable: true })
    renderLoaded({
      status: 'ended',
      nextEpisode: aNext({ isLocked: true }),
      frame: { scenes: [], elements: [anElement({ kind: 'title', title: 'In the beginning', reference: 'Genesis 1:1' })] },
    })

    fireEvent.click(screen.getByRole('button', { name: 'Open Genesis 1:1 in the reader' }))
    fireEvent.click(screen.getByRole('button', { name: 'See Pro' }))

    expect(exitFullscreen).toHaveBeenCalledTimes(2)
  })

  it('celebrates the series the episode completed and reports it once the person closes it', () => {
    const events = renderLoaded({ status: 'ended', pendingCelebrationEpisodeCount: 12 })

    expect(screen.getByRole('alertdialog', { name: 'You finished Genesis!' })).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: 'Amen' }))

    expect(events.handleSeriesCompletedShown.mock.calls).toEqual([[12]])
  })

  it('waits for an open settings sheet to close before celebrating', () => {
    renderLoaded({ status: 'ended', pendingCelebrationEpisodeCount: 12, openSheet: 'speed' })

    expect(screen.queryByRole('alertdialog', { name: 'You finished Genesis!' })).toBeNull()
  })

  it('keeps the celebration while another screen covers the player', () => {
    const events = fakePlayerEvents()
    render(
      <ScreenVisibilityContext value={false}>
        <EpisodePlayerContent state={aPlayerState(aPlayer({ status: 'ended', pendingCelebrationEpisodeCount: 12 }))} events={events} />
      </ScreenVisibilityContext>,
    )

    expect(screen.queryByRole('alertdialog', { name: 'You finished Genesis!' })).toBeNull()
    expect(events.handleSeriesCompletedShown).not.toHaveBeenCalled()
  })
})
