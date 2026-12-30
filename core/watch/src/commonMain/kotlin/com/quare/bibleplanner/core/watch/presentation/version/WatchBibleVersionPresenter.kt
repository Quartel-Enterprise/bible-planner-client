package com.quare.bibleplanner.core.watch.presentation.version

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.books.domain.model.BibleModel
import com.quare.bibleplanner.core.books.domain.usecase.GetBibleVersionsByLanguageUseCase
import com.quare.bibleplanner.core.books.domain.usecase.InitializeBibleVersionsUseCase
import com.quare.bibleplanner.core.books.domain.usecase.ObserveBibleVersionSyncEnabled
import com.quare.bibleplanner.core.books.domain.usecase.SetBibleVersionSyncEnabled
import com.quare.bibleplanner.core.books.domain.usecase.SetSelectedVersion
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.core.watch.domain.usecase.ScheduleWatchSync
import com.quare.bibleplanner.core.watch.presentation.trackAutomatically
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import software.quare.connectivity.NetworkConnectivityObserver
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/*
 * Why: a pick closes the screen, back to the reader, which shows the chapter in the new version once it is downloaded.
 * The watch downloads chapters, not versions, so every version of the list can be picked.
 */
class WatchBibleVersionPresenter internal constructor(
    private val coroutineScope: CoroutineScope,
    private val getBibleVersionsByLanguage: GetBibleVersionsByLanguageUseCase,
    private val observeSyncEnabled: ObserveBibleVersionSyncEnabled,
    private val setSyncEnabled: SetBibleVersionSyncEnabled,
    private val setSelectedVersion: SetSelectedVersion,
    private val initializeBibleVersions: InitializeBibleVersionsUseCase,
    private val scheduleWatchSync: ScheduleWatchSync,
    private val networkConnectivityObserver: NetworkConnectivityObserver,
    private val trackEvent: TrackEvent,
) {
    val uiState: StateFlow<WatchBibleVersionUiState>
        field = MutableStateFlow<WatchBibleVersionUiState>(WatchBibleVersionUiState.Loading)

    private val actionChannel = Channel<WatchBibleVersionUiAction>(Channel.BUFFERED)
    val uiAction: Flow<WatchBibleVersionUiAction> = actionChannel.receiveAsFlow()

    // Why: a downloaded list goes through the database, and saying it failed before it arrives would flash an error.
    private val listArrivalTime: Duration = 1.seconds

    // Why: what to show while the watch has no list.
    private val missingListState = MutableStateFlow<WatchBibleVersionUiState>(WatchBibleVersionUiState.Loading)

    init {
        observeVersions()
        downloadListWhenOnline()
    }

    fun onEvent(event: WatchBibleVersionUiEvent) {
        event.analytics.trackAutomatically(trackEvent)
        when (event) {
            is WatchBibleVersionUiEvent.OnVersionClick -> selectVersion(event.versionId)
            is WatchBibleVersionUiEvent.OnSyncToggle -> toggleSync(event.isNewValueOn)
            WatchBibleVersionUiEvent.OnRetryClick -> coroutineScope.launch { downloadList() }
        }
    }

    private fun observeVersions() {
        coroutineScope.launch {
            combine(
                getBibleVersionsByLanguage(),
                observeSyncEnabled(),
                missingListState,
            ) { versionsByLanguage, isSyncEnabled, missingState ->
                if (versionsByLanguage.isEmpty()) {
                    missingState
                } else {
                    WatchBibleVersionUiState.Loaded(
                        groups = versionsByLanguage.toGroups(),
                        isSyncEnabled = isSyncEnabled,
                    )
                }
            }.collect { state -> uiState.value = state }
        }
    }

    // Why: the connection coming back brings the list by itself, with no tap on "Try again".
    private fun downloadListWhenOnline() {
        coroutineScope.launch {
            networkConnectivityObserver.observe().collectLatest { isOnline ->
                if (isOnline) downloadList() else missingListState.value = WatchBibleVersionUiState.NoConnection
            }
        }
    }

    // Why: a list that did come shows by itself, whatever is set here.
    private suspend fun downloadList() {
        // Why: the app's start already refreshes the list the watch has.
        if (getBibleVersionsByLanguage().first().isNotEmpty()) return
        missingListState.value = WatchBibleVersionUiState.Loading
        // Why: a failure thrown out of the screen's scope would close the app instead of offering "Try again".
        suspendRunCatching { initializeBibleVersions() }
            .onFailure { throwable -> Logger.e(throwable) { "Could not download the Bible versions" } }
        delay(listArrivalTime)
        missingListState.value = if (networkConnectivityObserver.observe().first()) {
            WatchBibleVersionUiState.Failed
        } else {
            WatchBibleVersionUiState.NoConnection
        }
    }

    // Why: swiping the screen away right after the tap must not lose the change nor leave it for a later sync.
    private fun selectVersion(versionId: String) {
        coroutineScope.launch {
            withContext(NonCancellable) {
                if (setSelectedVersion(versionId)) {
                    trackEvent(
                        name = AnalyticsEventNames.BIBLE_VERSION_SELECTED,
                        params = mapOf(
                            AnalyticsParams.VERSION_ID to versionId,
                            AnalyticsParams.SOURCE to VERSIONS_SOURCE,
                        ),
                    )
                    scheduleWatchSync()
                }
            }
            actionChannel.send(WatchBibleVersionUiAction.Close)
        }
    }

    private fun toggleSync(isNewValueOn: Boolean) {
        coroutineScope.launch {
            withContext(NonCancellable) {
                if (setSyncEnabled(isNewValueOn)) scheduleWatchSync()
            }
        }
    }

    private fun Map<Language, List<BibleModel>>.toGroups(): List<WatchBibleVersionGroupModel> =
        map { (language, versions) ->
            WatchBibleVersionGroupModel(
                language = language,
                versions = versions.map { bible ->
                    WatchBibleVersionModel(
                        id = bible.version.id,
                        name = bible.version.name,
                        isSelected = bible.isSelected,
                    )
                },
            )
        }
}
