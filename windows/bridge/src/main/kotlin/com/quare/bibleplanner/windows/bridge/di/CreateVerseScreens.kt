package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.model.route.ShareVerseImageNavRoute
import com.quare.bibleplanner.core.model.route.ShareVerseNavRoute
import com.quare.bibleplanner.core.model.route.VerseNoteNavRoute
import com.quare.bibleplanner.core.model.route.toShareVerseRoute
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.verse.addnote.presentation.VerseNoteViewModel
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.VerseSelectionViewModel
import com.quare.bibleplanner.feature.verse.share.presentation.ShareVerseViewModel
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.verses.CardPhoto
import com.quare.bibleplanner.windows.bridge.screen.verses.ShareImageAction
import com.quare.bibleplanner.windows.bridge.screen.verses.ShareImageEvent
import com.quare.bibleplanner.windows.bridge.screen.verses.ShareImageMapper
import com.quare.bibleplanner.windows.bridge.screen.verses.ShareImageState
import com.quare.bibleplanner.windows.bridge.screen.verses.ShareVerseAction
import com.quare.bibleplanner.windows.bridge.screen.verses.ShareVerseEvent
import com.quare.bibleplanner.windows.bridge.screen.verses.ShareVerseState
import com.quare.bibleplanner.windows.bridge.screen.verses.VerseNoteEvent
import com.quare.bibleplanner.windows.bridge.screen.verses.VerseNoteState
import com.quare.bibleplanner.windows.bridge.screen.verses.VerseSelectionAction
import com.quare.bibleplanner.windows.bridge.screen.verses.VerseSelectionEvent
import com.quare.bibleplanner.windows.bridge.screen.verses.VerseSelectionState
import com.quare.bibleplanner.windows.bridge.screen.verses.VersesMapper
import kotlinx.serialization.json.Json
import org.koin.core.Koin
import org.koin.core.parameter.parametersOf

private val mapper = VersesMapper()
private val imageMapper = ShareImageMapper()

// Why: clearing its ViewModel also clears the selection, as leaving the panel does on the other UIs.
internal fun createVerseSelectionScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(VerseSelectionViewModel::class) { koin.get() }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state ->
            json.encodeToJsonElement(VerseSelectionState.serializer(), mapper.mapSelection(state))
        },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                mapper.mapSelectionActionOrNull(action)?.let { shown ->
                    onAction(json.encodeToJsonElement(VerseSelectionAction.serializer(), shown))
                }
            }
        },
        handleEvent = { event ->
            mapper
                .mapSelectionEventOrNull(json.decodeFromJsonElement(VerseSelectionEvent.serializer(), event))
                ?.let(viewModel::onEvent)
        },
        clear = holder::clear,
    )
}

internal fun createVerseNoteScreen(
    koin: Koin,
    json: Json,
    route: VerseNoteNavRoute,
): BridgeScreen {
    val holder = ViewModelHolder(VerseNoteViewModel::class) { koin.get { parametersOf(route) } }
    return ViewModelBridgeScreen(
        stateWatcher = holder.viewModel.stateWatcher,
        encodeState = { state -> json.encodeToJsonElement(VerseNoteState.serializer(), mapper.mapNote(state)) },
        watchActions = {},
        handleEvent = { event ->
            holder.viewModel.onEvent(
                mapper.mapNoteEvent(json.decodeFromJsonElement(VerseNoteEvent.serializer(), event)),
            )
        },
        clear = holder::clear,
    )
}

internal fun createShareVerseScreen(
    koin: Koin,
    json: Json,
    route: ShareVerseNavRoute,
): BridgeScreen {
    val holder = ViewModelHolder(ShareVerseViewModel::class) { koin.get { parametersOf(route) } }
    val viewModel = holder.viewModel
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state ->
            json.encodeToJsonElement(ShareVerseState.serializer(), mapper.mapShare(state))
        },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                mapper.mapShareActionOrNull(action)?.let { shown ->
                    onAction(json.encodeToJsonElement(ShareVerseAction.serializer(), shown))
                }
            }
        },
        handleEvent = { event ->
            viewModel.onEvent(mapper.mapShareEvent(json.decodeFromJsonElement(ShareVerseEvent.serializer(), event)))
        },
        clear = holder::clear,
    )
}

// Why: the composer keeps a ViewModel of its own, apart from the one of the choice it was opened from.
internal fun createShareImageScreen(
    koin: Koin,
    json: Json,
    route: ShareVerseImageNavRoute,
): BridgeScreen {
    val holder = ViewModelHolder(ShareVerseViewModel::class) { koin.get { parametersOf(route.toShareVerseRoute()) } }
    val viewModel = holder.viewModel
    val photo = CardPhoto()
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state ->
            json.encodeToJsonElement(
                ShareImageState.serializer(),
                imageMapper.mapState(
                    state = state,
                    fileName = viewModel.imageFileName,
                    photoPath = photo.pathOrNull(state.background),
                ),
            )
        },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                imageMapper.mapActionOrNull(action)?.let { asked ->
                    onAction(json.encodeToJsonElement(ShareImageAction.serializer(), asked))
                }
            }
        },
        handleEvent = { payload ->
            val event = json.decodeFromJsonElement(ShareImageEvent.serializer(), payload)
            if (event is ShareImageEvent.PickPhoto) photo.pick(event.path)
            imageMapper.mapEventOrNull(event)?.let(viewModel::onEvent)
        },
        clear = holder::clear,
    )
}
