package com.quare.bibleplanner.windows.bridge.di

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.books.util.getReadingLabel
import com.quare.bibleplanner.core.daystudy.domain.coordinator.DayStudyGenerationCoordinator
import com.quare.bibleplanner.core.daystudy.domain.usecase.GetDayPassagesForDayStudyUseCase
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.route.ChapterStudyNavRoute
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.DayStudyNavRoute
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.chapterstudy.presentation.viewmodel.ChapterStudyViewModel
import com.quare.bibleplanner.feature.daystudy.presentation.viewmodel.DayStudyBackgroundGenerationViewModel
import com.quare.bibleplanner.feature.daystudy.presentation.viewmodel.DayStudyRouteViewModel
import com.quare.bibleplanner.feature.daystudy.presentation.viewmodel.DayStudyViewModel
import com.quare.bibleplanner.windows.bridge.screen.BridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.ViewModelBridgeScreen
import com.quare.bibleplanner.windows.bridge.screen.study.BackgroundStudiesEvent
import com.quare.bibleplanner.windows.bridge.screen.study.BackgroundStudiesMapper
import com.quare.bibleplanner.windows.bridge.screen.study.BackgroundStudiesState
import com.quare.bibleplanner.windows.bridge.screen.study.ChapterStudyEvent
import com.quare.bibleplanner.windows.bridge.screen.study.ChapterStudyState
import com.quare.bibleplanner.windows.bridge.screen.study.DayStudyCardEvent
import com.quare.bibleplanner.windows.bridge.screen.study.DayStudyCardState
import com.quare.bibleplanner.windows.bridge.screen.study.DayStudyEvent
import com.quare.bibleplanner.windows.bridge.screen.study.DayStudyState
import com.quare.bibleplanner.windows.bridge.screen.study.StudyMapper
import com.quare.bibleplanner.windows.bridge.screen.study.StudyNotice
import com.quare.bibleplanner.windows.bridge.screen.study.dismissReadyNotice
import com.quare.bibleplanner.windows.bridge.screen.study.follow
import com.quare.bibleplanner.windows.bridge.screen.study.toDayStudyStarts
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.serialization.json.Json
import org.koin.core.Koin
import org.koin.core.parameter.parametersOf

private val mapper = StudyMapper()

// Why: the card on the day's page, which loads apart from the rest of the day.
internal fun createDayStudyCardScreen(
    koin: Koin,
    json: Json,
    route: DayNavRoute,
): BridgeScreen {
    val holder = ViewModelHolder(DayStudyViewModel::class) { koin.get() }
    val viewModel = holder.viewModel
    val navigator = koin.get<Navigator>()
    val getDayPassages = koin.get<GetDayPassagesForDayStudyUseCase>()
    val generationCoordinator = koin.get<DayStudyGenerationCoordinator>()
    getDayPassages(
        weekNumber = route.weekNumber,
        dayNumber = route.dayNumber,
        readingPlanType = ReadingPlanType.valueOf(route.readingPlanType),
    ).toDayStudyStarts(
        route = route,
        getLabel = { passages -> passages.getReadingLabel() },
    ).onEach(viewModel::onEvent)
        .launchIn(viewModel.viewModelScope)
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state -> json.encodeToJsonElement(DayStudyCardState.serializer(), mapper.mapCard(state)) },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                navigator.follow(
                    action = action,
                    route = route,
                )
                mapper.mapCardActionOrNull(action)?.let { notice ->
                    onAction(json.encodeToJsonElement(StudyNotice.serializer(), notice))
                }
            }
        },
        handleEvent = { payload ->
            val event = json.decodeFromJsonElement(DayStudyCardEvent.serializer(), payload)
            if (event == DayStudyCardEvent.Seen) generationCoordinator.dismissReadyNotice(route)
            mapper.mapCardEventOrNull(event)?.let(viewModel::onEvent)
        },
        clear = holder::clear,
    )
}

internal fun createDayStudyScreen(
    koin: Koin,
    json: Json,
    route: DayStudyNavRoute,
): BridgeScreen {
    val holder = ViewModelHolder(DayStudyRouteViewModel::class) { koin.get { parametersOf(route) } }
    val viewModel = holder.viewModel
    val navigator = koin.get<Navigator>()
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state -> json.encodeToJsonElement(DayStudyState.serializer(), mapper.mapDayStudy(state)) },
        watchActions = { onAction ->
            viewModel.actionWatcher.observe { action ->
                onAction(json.encodeToJsonElement(StudyNotice.serializer(), mapper.mapDayStudyAction(action)))
            }
        },
        handleEvent = { payload ->
            val event = json.decodeFromJsonElement(DayStudyEvent.serializer(), payload)
            if (event == DayStudyEvent.Back) navigator.navigateBackFrom(route)
            mapper.mapDayStudyEventOrNull(event)?.let(viewModel::onEvent)
        },
        clear = holder::clear,
    )
}

internal fun createChapterStudyScreen(
    koin: Koin,
    json: Json,
    route: ChapterStudyNavRoute,
): BridgeScreen {
    val holder = ViewModelHolder(ChapterStudyViewModel::class) { koin.get { parametersOf(route) } }
    val viewModel = holder.viewModel
    val navigator = koin.get<Navigator>()
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state ->
            json.encodeToJsonElement(ChapterStudyState.serializer(), mapper.mapChapterStudy(state))
        },
        watchActions = {},
        handleEvent = { payload ->
            val event = json.decodeFromJsonElement(ChapterStudyEvent.serializer(), payload)
            if (event == ChapterStudyEvent.Back) navigator.navigateBackFrom(route)
            mapper
                .mapChapterStudyEventOrNull(
                    event = event,
                    state = viewModel.uiState.value,
                )?.let(viewModel::onEvent)
        },
        clear = holder::clear,
    )
}

// Why: open while the app is, whatever screen is in view, since a study goes on after its page closes.
internal fun createBackgroundStudiesScreen(
    koin: Koin,
    json: Json,
): BridgeScreen {
    val holder = ViewModelHolder(DayStudyBackgroundGenerationViewModel::class) { koin.get() }
    val viewModel = holder.viewModel
    val backgroundMapper = BackgroundStudiesMapper()
    return ViewModelBridgeScreen(
        stateWatcher = viewModel.stateWatcher,
        encodeState = { state ->
            json.encodeToJsonElement(
                serializer = BackgroundStudiesState.serializer(),
                value = backgroundMapper.mapState(state),
            )
        },
        watchActions = {},
        handleEvent = { payload ->
            backgroundMapper
                .mapEventOrNull(
                    event = json.decodeFromJsonElement(
                        deserializer = BackgroundStudiesEvent.serializer(),
                        element = payload,
                    ),
                    state = viewModel.uiState.value,
                )?.let(viewModel::onEvent)
        },
        clear = holder::clear,
    )
}
