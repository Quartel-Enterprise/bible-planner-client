package com.quare.bibleplanner.feature.readingplan.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.books.domain.model.reference.toReadNavRoute
import com.quare.bibleplanner.core.books.domain.usecase.CalculateBibleProgressUseCase
import com.quare.bibleplanner.core.books.domain.usecase.ResolveResumeReadTarget
import com.quare.bibleplanner.core.covers.domain.finale.BookFinales
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.date.GetToday
import com.quare.bibleplanner.core.loginnudge.domain.usecase.RequestLoginNudgeIfNeeded
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.plan.PlanDayRef
import com.quare.bibleplanner.core.model.plan.PlansModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.plan.WeekPlanModel
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.DeleteAllProgressNavRoute
import com.quare.bibleplanner.core.model.route.EditPlanStartDateNavRoute
import com.quare.bibleplanner.core.plan.domain.usecase.ResolvePlanStatus
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.observe
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.toAnalyticsValue
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.review.domain.model.ReviewTrigger
import com.quare.bibleplanner.core.review.domain.usecase.RequestReviewIfNeeded
import com.quare.bibleplanner.feature.readingplan.domain.tracker.BibleProgressMilestoneTracker
import com.quare.bibleplanner.feature.readingplan.domain.tracker.ReadingStreakMilestoneTracker
import com.quare.bibleplanner.feature.readingplan.domain.usecase.FindFirstWeekWithUnreadBook
import com.quare.bibleplanner.feature.readingplan.domain.usecase.GetPlanMotivationMessage
import com.quare.bibleplanner.feature.readingplan.domain.usecase.GetSelectedReadingPlanFlow
import com.quare.bibleplanner.feature.readingplan.domain.usecase.ObservePlansByWeek
import com.quare.bibleplanner.feature.readingplan.domain.usecase.SetSelectedReadingPlan
import com.quare.bibleplanner.feature.readingplan.domain.usecase.UpdateDayReadStatus
import com.quare.bibleplanner.feature.readingplan.presentation.factory.ReadingPlanStateFactory
import com.quare.bibleplanner.feature.readingplan.presentation.helper.WeekExpansion
import com.quare.bibleplanner.feature.readingplan.presentation.mapper.DeleteProgressMapper
import com.quare.bibleplanner.feature.readingplan.presentation.mapper.WeeksPlanPresentationMapper
import com.quare.bibleplanner.feature.readingplan.presentation.mapper.applyReadOverride
import com.quare.bibleplanner.feature.readingplan.presentation.model.OverflowOption
import com.quare.bibleplanner.feature.readingplan.presentation.model.ReadingPlanUiAction
import com.quare.bibleplanner.feature.readingplan.presentation.model.ReadingPlanUiEvent
import com.quare.bibleplanner.feature.readingplan.presentation.model.ReadingPlanUiState
import com.quare.bibleplanner.feature.readingplan.presentation.model.WeekGroup
import com.quare.bibleplanner.feature.readingplan.presentation.model.WeekPlanPresentationModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

class ReadingPlanViewModel internal constructor(
    private val setSelectedReadingPlan: SetSelectedReadingPlan,
    private val getPlanMotivationMessage: GetPlanMotivationMessage,
    private val resolvePlanStatus: ResolvePlanStatus,
    private val resolveResumeReadTarget: ResolveResumeReadTarget,
    private val weeksPlanPresentationMapper: WeeksPlanPresentationMapper,
    private val deleteProgressMapper: DeleteProgressMapper,
    private val updateDayReadStatus: UpdateDayReadStatus,
    private val requestLoginNudgeIfNeeded: RequestLoginNudgeIfNeeded,
    private val bookFinales: BookFinales,
    private val navigator: Navigator,
    private val currentTimestampProvider: CurrentTimestampProvider,
    private val getToday: GetToday,
    private val requestReviewIfNeeded: RequestReviewIfNeeded,
    factory: ReadingPlanStateFactory,
    observePlansByWeek: ObservePlansByWeek,
    getSelectedReadingPlanFlow: GetSelectedReadingPlanFlow,
    calculateBibleProgress: CalculateBibleProgressUseCase,
    findFirstWeekWithUnreadBook: FindFirstWeekWithUnreadBook,
    trackEvent: TrackEvent,
    bibleProgressMilestoneTracker: BibleProgressMilestoneTracker,
    readingStreakMilestoneTracker: ReadingStreakMilestoneTracker,
) : TrackedViewModel<ReadingPlanUiEvent>(trackEvent) {
    val uiState: StateFlow<ReadingPlanUiState>
        field = MutableStateFlow<ReadingPlanUiState>(factory.createFirstState())

    val uiAction: SharedFlow<ReadingPlanUiAction>
        field = MutableSharedFlow<ReadingPlanUiAction>()

    // Why: SwiftUI can't collect a Flow; it observes the screen through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<ReadingPlanUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<ReadingPlanUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    private var currentPlansModel: PlansModel? = null
    private var currentBibleProgress: Float = 0f
    private val weekExpansion = WeekExpansion(findFirstWeekWithUnreadBook)
    private val pendingReadOverrides = mutableMapOf<DayReadKey, Boolean>()
    private var resumeReadingJob: Job? = null

    init {
        observe(calculateBibleProgress()) { progress ->
            currentBibleProgress = progress
            uiState.update { currentState ->
                when (currentState) {
                    is ReadingPlanUiState.Loaded -> {
                        val rawWeeks = currentState.weekPlans.map { it.weekPlan }
                        currentState.copy(
                            progress = progress,
                            motivationMessage = getPlanMotivationMessage(rawWeeks, progress),
                        )
                    }

                    is ReadingPlanUiState.Loading -> currentState
                }
            }
            if (bibleProgressMilestoneTracker.onProgress(progress)) {
                requestReview(ReviewTrigger.PROGRESS_MILESTONE)
            }
        }
        // Why: either flow can emit first, and the first load must expand the week of the selected plan.
        observe(
            combine(
                observePlansByWeek(),
                getSelectedReadingPlanFlow().distinctUntilChanged().onEach(::showPlanWhileLoading),
                ::Pair,
            ),
        ) { (plansModel, selectedPlan) ->
            showPlans(
                plansModel = plansModel,
                selectedPlan = selectedPlan,
            )
            // Why: the stored days, since a tap shows its day as read before the mark is saved.
            val hasReachedMilestone = readingStreakMilestoneTracker.onDaysChange(
                plan = selectedPlan,
                days = plansModel.weeksFor(selectedPlan).flatMap { it.days },
            )
            if (hasReachedMilestone) {
                requestReview(ReviewTrigger.STREAK_MILESTONE)
            }
        }
    }

    // Why: the store takes its time to answer, and the plan must not wait for it to show the next change.
    private fun requestReview(trigger: ReviewTrigger) {
        viewModelScope.launch { requestReviewIfNeeded(trigger) }
    }

    private fun showPlanWhileLoading(selectedPlan: ReadingPlanType) {
        updateState { state ->
            when (state) {
                is ReadingPlanUiState.Loaded -> state
                is ReadingPlanUiState.Loading -> state.copy(selectedReadingPlan = selectedPlan)
            }
        }
    }

    private fun showPlans(
        plansModel: PlansModel,
        selectedPlan: ReadingPlanType,
    ) {
        // Why: read before the reconciliation, which drops the overrides these plans confirm.
        val isUnmarking = pendingReadOverrides.values.any { isRead -> !isRead }
        reconcileReadOverrides(plansModel)
        currentPlansModel = plansModel
        val selectedWeeks = plansModel.withReadOverrides().weeksFor(selectedPlan)
        val weekToResume = weekExpansion.onWeeksChange(
            plan = selectedPlan,
            storedWeeks = plansModel.weeksFor(selectedPlan),
            shownWeeks = selectedWeeks,
            isUnmarking = isUnmarking,
        )
        updateState { state ->
            buildLoadedState(
                selectedPlan = selectedPlan,
                selectedWeeks = selectedWeeks,
                base = state,
                scrollToWeekNumber = weekToResume ?: state.scrollToWeekNumber,
                scrollToWeekIsAutomatic = weekToResume != null || state.scrollToWeekIsAutomatic,
            )
        }
    }

    override fun handleEvent(event: ReadingPlanUiEvent) {
        when (event) {
            is ReadingPlanUiEvent.OnPlanClick -> {
                if (event.type != uiState.value.selectedReadingPlan) {
                    trackEvent(
                        name = AnalyticsEventNames.PLAN_SELECTED,
                        params = mapOf(AnalyticsParams.PLAN_TYPE to event.type.toAnalyticsValue()),
                    )
                }
                changeOrderMenuVisibility(false)
                viewModelScope.launch {
                    setSelectedReadingPlan(event.type)
                }
            }

            is ReadingPlanUiEvent.OnWeekExpandClick -> toggleWeekExpansion(event.weekNumber)

            is ReadingPlanUiEvent.OnDayReadClick -> onDayReadClick(event)

            is ReadingPlanUiEvent.OnDayClick -> navigator.navigate(
                DayNavRoute(
                    dayNumber = event.dayNumber,
                    weekNumber = event.weekNumber,
                    readingPlanType = uiState.value.selectedReadingPlan.name,
                ),
            )

            is ReadingPlanUiEvent.OnResumeReadingClick -> onResumeReadingClick(event)

            ReadingPlanUiEvent.OnOverflowClick -> changeMenuVisibility(true)

            ReadingPlanUiEvent.OnOverflowDismiss -> changeMenuVisibility(false)

            ReadingPlanUiEvent.OnOrderMenuClick -> changeOrderMenuVisibility(true)

            ReadingPlanUiEvent.OnOrderMenuDismiss -> changeOrderMenuVisibility(false)

            is ReadingPlanUiEvent.OnOverflowOptionClick -> {
                changeMenuVisibility(false)
                onOverflowOptionClick(event.option)
            }

            ReadingPlanUiEvent.OnToggleUpcomingExpanded -> {
                getLoadedState()?.let { state ->
                    val isExpanded = !state.upcomingExpanded
                    updateLoaded { it.copy(upcomingExpanded = isExpanded) }
                    trackGroupToggled(
                        group = GROUP_UPCOMING,
                        isExpanded = isExpanded,
                    )
                }
            }

            ReadingPlanUiEvent.OnToggleCompletedExpanded -> {
                getLoadedState()?.let { state ->
                    val isExpanded = !state.completedExpanded
                    updateLoaded { it.copy(completedExpanded = isExpanded) }
                    trackGroupToggled(
                        group = GROUP_COMPLETED,
                        isExpanded = isExpanded,
                    )
                }
            }

            ReadingPlanUiEvent.OnGoToActiveRowClick ->
                scrollAndFlashToDay(getLoadedState()?.planStatus?.nextDay)

            ReadingPlanUiEvent.OnSkipToTodayClick ->
                scrollAndFlashToDay(getLoadedState()?.planStatus?.todayDay)

            ReadingPlanUiEvent.OnScrollToTopClick -> {
                updateState { state ->
                    when (state) {
                        is ReadingPlanUiState.Loaded -> state.copy(scrollToTop = true)
                        is ReadingPlanUiState.Loading -> state.copy(scrollToTop = true)
                    }
                }
            }

            is ReadingPlanUiEvent.OnScrollStateChange -> {
                updateState { state ->
                    when (state) {
                        is ReadingPlanUiState.Loaded -> state.copy(isScrolledDown = event.isScrolledDown)
                        is ReadingPlanUiState.Loading -> state.copy(isScrolledDown = event.isScrolledDown)
                    }
                }
            }

            is ReadingPlanUiEvent.OnActiveRowVisibilityChange -> {
                updateState { state ->
                    when (state) {
                        is ReadingPlanUiState.Loaded -> state.copy(isActiveRowVisible = event.isActiveRowVisible)
                        is ReadingPlanUiState.Loading -> state.copy(isActiveRowVisible = event.isActiveRowVisible)
                    }
                }
            }

            ReadingPlanUiEvent.OnScrollToWeekCompleted -> {
                updateState { state ->
                    when (state) {
                        is ReadingPlanUiState.Loaded -> state.copy(
                            scrollToWeekNumber = 0,
                            scrollToWeekIsAutomatic = false,
                        )

                        is ReadingPlanUiState.Loading -> state.copy(
                            scrollToWeekNumber = 0,
                            scrollToWeekIsAutomatic = false,
                        )
                    }
                }
            }

            ReadingPlanUiEvent.OnScrollToTopCompleted -> {
                updateState { state ->
                    when (state) {
                        is ReadingPlanUiState.Loaded -> state.copy(scrollToTop = false)
                        is ReadingPlanUiState.Loading -> state.copy(scrollToTop = false)
                    }
                }
            }

            ReadingPlanUiEvent.OnFlashCompleted -> {
                updateLoaded { state ->
                    state.copy(flashTargetGlobalIndex = 0)
                }
            }

            ReadingPlanUiEvent.OnEditPlanClick -> navigator.navigate(EditPlanStartDateNavRoute)
        }
    }

    private fun toggleWeekExpansion(weekNumber: Int) {
        weekExpansion.toggle(weekNumber)
        updateLoaded { state ->
            state.copy(weekPlans = state.weekPlans.map { it.weekPlan }.mapToPresentation(getToday()))
        }
        trackEvent(
            name = AnalyticsEventNames.PLAN_WEEK_TOGGLED,
            params = mapOf(
                AnalyticsParams.WEEK_NUMBER to weekNumber,
                AnalyticsParams.IS_EXPANDED to (weekNumber in weekExpansion.expandedWeeks),
            ),
        )
    }

    private fun trackGroupToggled(
        group: String,
        isExpanded: Boolean,
    ) {
        trackEvent(
            name = AnalyticsEventNames.PLAN_GROUP_TOGGLED,
            params = mapOf(
                AnalyticsParams.GROUP to group,
                AnalyticsParams.IS_EXPANDED to isExpanded,
            ),
        )
    }

    private fun scrollAndFlashToDay(dayRef: PlanDayRef?) {
        if (dayRef == null) return
        weekExpansion.expand(dayRef.weekNumber)
        updateLoaded { state ->
            val targetGroup = state.weekPlans
                .find { it.weekPlan.number == dayRef.weekNumber }
                ?.group
            state.copy(
                weekPlans = state.weekPlans.map { it.weekPlan }.mapToPresentation(getToday()),
                upcomingExpanded = state.upcomingExpanded || targetGroup == WeekGroup.Upcoming,
                completedExpanded = state.completedExpanded || targetGroup == WeekGroup.Completed,
                scrollToWeekNumber = dayRef.weekNumber,
                scrollToWeekIsAutomatic = false,
                flashTargetGlobalIndex = dayRef.globalIndex,
            )
        }
    }

    private fun onResumeReadingClick(event: ReadingPlanUiEvent.OnResumeReadingClick) {
        // Why: resolving reads the books first, so a second tap meanwhile would open the reader twice.
        if (resumeReadingJob?.isActive == true) return
        val passages = (uiState.value as? ReadingPlanUiState.Loaded)
            ?.findDay(
                weekNumber = event.weekNumber,
                dayNumber = event.dayNumber,
            )?.passages
            .orEmpty()
        resumeReadingJob = viewModelScope.launch {
            resolveResumeReadTarget(passages).getOrNull()?.let { target ->
                navigator.navigate(target.toReadNavRoute())
            } ?: handleEvent(
                ReadingPlanUiEvent.OnDayClick(
                    dayNumber = event.dayNumber,
                    weekNumber = event.weekNumber,
                ),
            )
        }
    }

    private fun onDayReadClick(event: ReadingPlanUiEvent.OnDayReadClick) {
        val currentUiState = uiState.value
        if (currentUiState !is ReadingPlanUiState.Loaded) return
        val selectedPlan = currentUiState.selectedReadingPlan
        val day = currentUiState.findDay(
            weekNumber = event.weekNumber,
            dayNumber = event.dayNumber,
        ) ?: return
        val newReadStatus = !day.isRead
        trackEvent(
            name = AnalyticsEventNames.DAY_READ_TOGGLED,
            params = mapOf(
                AnalyticsParams.PLAN_TYPE to selectedPlan.toAnalyticsValue(),
                AnalyticsParams.WEEK_NUMBER to event.weekNumber,
                AnalyticsParams.DAY_NUMBER to event.dayNumber,
                AnalyticsParams.IS_READ to newReadStatus,
                AnalyticsParams.SOURCE to SOURCE_PLAN_LIST,
            ),
        )
        val currentWeekBefore = currentUiState.weekPlans
            .firstOrNull { it.group == WeekGroup.Current }
            ?.weekPlan
            ?.number

        val readKey = DayReadKey(
            plan = selectedPlan,
            weekNumber = event.weekNumber,
            dayNumber = event.dayNumber,
        )
        pendingReadOverrides[readKey] = newReadStatus
        focusCurrentWeekIfJustCompleted(
            completedWeekNumber = event.weekNumber,
            currentWeekBefore = currentWeekBefore,
            didMarkRead = newReadStatus,
            plan = selectedPlan,
        )
        rebuildLoadedFromCurrentModel()

        viewModelScope.launch {
            val finishedBooks = bookFinales.findFinishedBy {
                updateDayReadStatus(
                    weekNumber = event.weekNumber,
                    dayNumber = event.dayNumber,
                    readingPlanType = selectedPlan,
                    isRead = newReadStatus,
                )
            }
            bookFinales.presentLastOf(
                finishedBooks = finishedBooks,
                onOver = requestLoginNudgeIfNeeded::invoke,
            )
        }
    }

    private fun focusCurrentWeekIfJustCompleted(
        completedWeekNumber: Int,
        currentWeekBefore: Int?,
        didMarkRead: Boolean,
        plan: ReadingPlanType,
    ) {
        if (!didMarkRead || completedWeekNumber != currentWeekBefore) return
        val effectiveWeeks = currentPlansModel?.withReadOverrides()?.weeksFor(plan).orEmpty()
        val isWeekComplete = effectiveWeeks
            .find { it.number == completedWeekNumber }
            ?.days
            ?.all { it.isRead } == true
        if (!isWeekComplete) return
        val newCurrentWeek = effectiveWeeks
            .firstOrNull { week -> week.days.any { !it.isRead } }
            ?.number
        weekExpansion.expandOnly(newCurrentWeek)
    }

    private fun rebuildLoadedFromCurrentModel() {
        val model = currentPlansModel ?: return
        updateLoaded { state ->
            buildLoadedState(
                selectedPlan = state.selectedReadingPlan,
                selectedWeeks = model.withReadOverrides().weeksFor(state.selectedReadingPlan),
                base = state,
            )
        }
    }

    private fun PlansModel.withReadOverrides(): PlansModel {
        val nowMillis = currentTimestampProvider.getCurrentTimestamp()
        return pendingReadOverrides.entries.fold(this) { plans, (key, isRead) ->
            plans.applyReadOverride(
                readingPlanType = key.plan,
                weekNumber = key.weekNumber,
                dayNumber = key.dayNumber,
                isRead = isRead,
                nowMillis = nowMillis,
            )
        }
    }

    private fun reconcileReadOverrides(authoritative: PlansModel) {
        pendingReadOverrides.entries.removeAll { (key, isRead) ->
            val day = authoritative
                .weeksFor(key.plan)
                .find { it.number == key.weekNumber }
                ?.days
                ?.find { it.number == key.dayNumber }
            day != null && day.isRead == isRead
        }
    }

    private fun changeMenuVisibility(isShowing: Boolean) {
        updateState { state ->
            when (state) {
                is ReadingPlanUiState.Loaded -> state.copy(isShowingMenu = isShowing)
                is ReadingPlanUiState.Loading -> state.copy(isShowingMenu = isShowing)
            }
        }
    }

    private fun changeOrderMenuVisibility(isShowing: Boolean) {
        updateState { state ->
            when (state) {
                is ReadingPlanUiState.Loaded -> state.copy(isShowingOrderMenu = isShowing)
                is ReadingPlanUiState.Loading -> state.copy(isShowingOrderMenu = isShowing)
            }
        }
    }

    private fun buildLoadedState(
        selectedPlan: ReadingPlanType,
        selectedWeeks: List<WeekPlanModel>,
        base: ReadingPlanUiState,
        scrollToWeekNumber: Int = base.scrollToWeekNumber,
        scrollToWeekIsAutomatic: Boolean = base.scrollToWeekIsAutomatic,
    ): ReadingPlanUiState.Loaded {
        val loadedBase = base as? ReadingPlanUiState.Loaded
        val today = getToday()
        return ReadingPlanUiState.Loaded(
            weekPlans = selectedWeeks.mapToPresentation(today),
            progress = currentBibleProgress,
            motivationMessage = getPlanMotivationMessage(selectedWeeks, currentBibleProgress),
            planStatus = resolvePlanStatus(
                weeks = selectedWeeks,
                today = today,
            ),
            upcomingExpanded = loadedBase?.upcomingExpanded ?: false,
            completedExpanded = loadedBase?.completedExpanded ?: false,
            flashTargetGlobalIndex = loadedBase?.flashTargetGlobalIndex ?: 0,
            selectedReadingPlan = selectedPlan,
            isShowingMenu = base.isShowingMenu,
            isShowingOrderMenu = base.isShowingOrderMenu,
            scrollToWeekNumber = scrollToWeekNumber,
            scrollToWeekIsAutomatic = scrollToWeekIsAutomatic,
            scrollToTop = base.scrollToTop,
            isScrolledDown = base.isScrolledDown,
            isActiveRowVisible = base.isActiveRowVisible,
        )
    }

    private fun getLoadedState(): ReadingPlanUiState.Loaded? = uiState.value as? ReadingPlanUiState.Loaded

    private fun updateLoaded(transform: (ReadingPlanUiState.Loaded) -> ReadingPlanUiState.Loaded) {
        uiState.update { state ->
            when (state) {
                is ReadingPlanUiState.Loaded -> transform(state)
                is ReadingPlanUiState.Loading -> state
            }
        }
    }

    private fun updateState(transform: (ReadingPlanUiState) -> ReadingPlanUiState) {
        uiState.update(transform)
    }

    private fun PlansModel.weeksFor(plan: ReadingPlanType): List<WeekPlanModel> = when (plan) {
        ReadingPlanType.CHRONOLOGICAL -> chronologicalOrder
        ReadingPlanType.BOOKS -> booksOrder
    }

    private fun onOverflowOptionClick(option: OverflowOption) {
        when (option) {
            OverflowOption.DELETE_PROGRESS -> onDeleteProgressClick()
            OverflowOption.EDIT_START_DAY -> navigator.navigate(EditPlanStartDateNavRoute)
        }
    }

    private fun onDeleteProgressClick() {
        when (deleteProgressMapper.map(uiState.value)) {
            true -> navigator.navigate(DeleteAllProgressNavRoute)
            false -> emitUiAction(ReadingPlanUiAction.ShowNoProgressToDelete)
            null -> Unit
        }
    }

    private fun List<WeekPlanModel>.mapToPresentation(today: LocalDate): List<WeekPlanPresentationModel> =
        weeksPlanPresentationMapper.map(
            weeks = this,
            expandedWeeks = weekExpansion.expandedWeeks,
            today = today,
        )

    private fun emitUiAction(action: ReadingPlanUiAction) {
        viewModelScope.launch {
            uiAction.emit(action)
        }
    }

    private data class DayReadKey(
        val plan: ReadingPlanType,
        val weekNumber: Int,
        val dayNumber: Int,
    )

    private companion object {
        const val SOURCE_PLAN_LIST = "plan_list"
        const val GROUP_UPCOMING = "upcoming"
        const val GROUP_COMPLETED = "completed"
    }
}
