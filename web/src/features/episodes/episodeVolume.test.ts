import { beforeEach, describe, expect, it } from 'vitest'

import { readStoredVolume, saveEpisodeVolume, volumeAt, withMuteToggled } from './episodeVolume'

const STORAGE_KEY = 'bible-planner-episode-volume'

describe('the episode volume', () => {
  beforeEach(() => {
    localStorage.clear()
  })

  it('starts at full volume with the sound on', () => {
    expect(readStoredVolume()).toEqual({ percent: 100, isMuted: false })
  })

  it('remembers what was set', () => {
    saveEpisodeVolume({ percent: 35, isMuted: true })

    expect(readStoredVolume()).toEqual({ percent: 35, isMuted: true })
  })

  it.each(['not json', '3', '{"percent":250}', '{"percent":"40","isMuted":"yes"}'])(
    'falls back to full volume for a stored value it cannot read: %s',
    (stored) => {
      localStorage.setItem(STORAGE_KEY, stored)

      expect(readStoredVolume()).toEqual({ percent: 100, isMuted: false })
    },
  )

  it('mutes at 0 and brings the sound back above it', () => {
    expect(volumeAt(0)).toEqual({ percent: 0, isMuted: true })
    expect(volumeAt(5)).toEqual({ percent: 5, isMuted: false })
  })

  it('keeps the volume while muted, and unmutes to a sound that is heard after a drag to 0', () => {
    expect(withMuteToggled({ percent: 40, isMuted: false })).toEqual({ percent: 40, isMuted: true })
    expect(withMuteToggled({ percent: 40, isMuted: true })).toEqual({ percent: 40, isMuted: false })
    expect(withMuteToggled({ percent: 0, isMuted: true })).toEqual({ percent: 50, isMuted: false })
  })
})
