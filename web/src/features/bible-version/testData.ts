import { vi } from 'vitest'

import type { BibleVersion, BibleVersionEvents, BibleVersionsState } from './model'

/** Builders of the presenter's plain values, so each test states only what it is about. */

export function aVersion(overrides: Partial<BibleVersion> = {}): BibleVersion {
  return {
    id: 'NVI',
    name: 'Nova Versão Internacional',
    isSelected: false,
    isWaitingForDownload: false,
    hasPendingUpdate: false,
    downloadStatus: 'not_started',
    progress: 0,
    progressText: '',
    sizeInBytes: 4_560_000,
    downloadedBytes: null,
    ...overrides,
  }
}

export function aState(overrides: Partial<BibleVersionsState> = {}): BibleVersionsState {
  return {
    status: 'success',
    groups: [
      {
        language: 'pt-BR',
        versions: [
          aVersion({ id: 'ACF', name: 'Almeida Corrigida Fiel', isSelected: true, downloadStatus: 'downloaded' }),
          aVersion(),
        ],
      },
      { language: 'en', versions: [aVersion({ id: 'KJV', name: 'King James Version' })] },
    ],
    searchQuery: '',
    searchCorrection: null,
    filterOptions: [
      { type: 'downloaded', isSelected: false, group: 'downloads' },
      { type: 'pt-BR', isSelected: false, group: 'language' },
      { type: 'en', isSelected: false, group: 'language' },
    ],
    isFiltering: false,
    hasNoResults: false,
    isSyncEnabled: true,
    isLoggedIn: true,
    ...overrides,
  }
}

export function fakeEvents() {
  return {
    handleSelect: vi.fn<(versionId: string) => void>(),
    handleDownload: vi.fn<(versionId: string) => void>(),
    handlePause: vi.fn<(versionId: string) => void>(),
    handleResume: vi.fn<(versionId: string) => void>(),
    handleUpdate: vi.fn<(versionId: string) => void>(),
    handleDelete: vi.fn<(versionId: string) => void>(),
    handleSearchQueryChange: vi.fn<(query: string) => void>(),
    handleSearchSuggestionClick: vi.fn<(versionId: string) => boolean>(() => true),
    handleFilterToggle: vi.fn<(filter: string) => void>(),
    handleFilterMenuOpenChange: vi.fn<(isOpen: boolean) => void>(),
    handleClearFilters: vi.fn<() => void>(),
    handleSyncToggle: vi.fn<(isOn: boolean) => void>(),
    handleSyncBlockedClick: vi.fn<() => void>(),
    handleRetry: vi.fn<() => void>(),
    handleDismiss: vi.fn<() => void>(),
  } satisfies BibleVersionEvents
}
