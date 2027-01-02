@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.bibleversion.presentation.BibleVersionViewModel
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionUiEvent
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionsUiState
import org.koin.mp.KoinPlatform

/*
 * Why: TypeScript can't use the sealed BibleVersionsUiState, an enum or a Long, so the versions cross as plain
 * values: status is "loading", "error" or "success", and groups (empty until it succeeds, or when nothing matches)
 * keep the order the ViewModel gives the languages. A filter option's type is "downloaded" or a language's locale tag,
 * as group.language is. searchCorrection is set when a typo shows the closest name's versions; its suggestion ids are
 * version ids.
 */
class JsBibleVersionsState internal constructor(
    val status: String,
    val groups: Array<JsBibleVersionGroup>,
    val searchQuery: String,
    val searchCorrection: JsSearchCorrection?,
    val filterOptions: Array<JsFilterOption>,
    val isFiltering: Boolean,
    val hasNoResults: Boolean,
    val isSyncEnabled: Boolean,
    val isLoggedIn: Boolean,
    val failureCause: String?,
)

// Why: language is the Language's locale tag ("en", "pt-BR", "es"), as the other presenters give it; the web names it.
class JsBibleVersionGroup internal constructor(
    val language: String,
    val versions: Array<JsBibleVersion>,
)

/*
 * Why: downloadStatus is "not_started", "downloading", "paused" or "downloaded", progress the download's share from
 * 0 to 1 (0 unless it is in progress) and progressText that share as the apps write the percentage ("" unless in
 * progress). sizeInBytes is null when the server didn't say, and downloadedBytes the part of it downloaded (null unless
 * in progress with a size). isWaitingForDownload marks the version picked on another device, which this one selects once
 * it is downloaded.
 */
class JsBibleVersion internal constructor(
    val id: String,
    val name: String,
    val isSelected: Boolean,
    val isWaitingForDownload: Boolean,
    val hasPendingUpdate: Boolean,
    val downloadStatus: String,
    val progress: Double,
    val progressText: String,
    val sizeInBytes: Double?,
    val downloadedBytes: Double?,
)

/*
 * Why: the Bible versions, a screen on phones and a dialog on wide windows. React reaches its ViewModel through this
 * presenter, which maps its state to exported types and clears its ViewModelHolder on dispose(). The web's Koin graph
 * downloads versions in the page (InProcessBibleVersionDownloader), so download, pause, resume and update work as on
 * the other platforms while the page stays open; delete opens the shared confirmation route, and dismiss pops the
 * route.
 */
class BibleVersionPresenter {
    private val holder = ViewModelHolder(BibleVersionViewModel::class) { KoinPlatform.getKoin().get() }

    fun observeState(onChange: (JsBibleVersionsState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    fun handleSelect(versionId: String) {
        send(BibleVersionUiEvent.OnSelect(versionId))
    }

    fun handleDownload(versionId: String) {
        send(BibleVersionUiEvent.OnDownload(versionId))
    }

    fun handlePause(versionId: String) {
        send(BibleVersionUiEvent.OnPause(versionId))
    }

    fun handleResume(versionId: String) {
        send(BibleVersionUiEvent.OnResume(versionId))
    }

    fun handleUpdate(versionId: String) {
        send(BibleVersionUiEvent.OnUpdate(versionId))
    }

    fun handleDelete(versionId: String) {
        send(BibleVersionUiEvent.OnDelete(versionId))
    }

    fun handleSearchQueryChange(query: String) {
        send(BibleVersionUiEvent.OnSearchQueryChange(query))
    }

    // Why: a suggestion no longer on screen (the search changed meanwhile) is ignored, and false tells the field so.
    fun handleSearchSuggestionClick(versionId: String): Boolean {
        val state = holder.viewModel.uiState.value as? BibleVersionsUiState.Success ?: return false
        val suggestion = state.searchCorrection?.suggestions?.find { it.id == versionId } ?: return false
        send(BibleVersionUiEvent.OnSearchSuggestionClick(suggestion))
        return true
    }

    fun handleFilterToggle(filter: String) {
        send(BibleVersionUiEvent.OnToggleFilter(filter.toBibleVersionFilterType() ?: return))
    }

    fun handleFilterMenuOpenChange(isOpen: Boolean) {
        send(if (isOpen) BibleVersionUiEvent.OnToggleFilterMenu else BibleVersionUiEvent.OnDismissFilterMenu)
    }

    fun handleClearFilters() {
        send(BibleVersionUiEvent.OnClearFiltersClick)
    }

    fun handleSyncToggle(isOn: Boolean) {
        send(BibleVersionUiEvent.SyncToggleClicked(isOn))
    }

    // Why: logged out, the switch stays tappable, so the tap can explain that syncing needs an account.
    fun handleSyncBlockedClick() {
        send(BibleVersionUiEvent.SyncToggleBlockedClicked)
    }

    fun handleRetry() {
        send(BibleVersionUiEvent.TryToDownloadBibleVersionsAgain)
    }

    fun handleDismiss() {
        send(BibleVersionUiEvent.OnDismiss)
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: BibleVersionUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
