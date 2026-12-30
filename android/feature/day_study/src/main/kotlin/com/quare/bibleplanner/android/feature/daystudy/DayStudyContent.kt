package com.quare.bibleplanner.android.feature.daystudy

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.fold.BookTopBarEndSpacer
import com.quare.bibleplanner.android.designsystem.fold.WindowFold
import com.quare.bibleplanner.android.designsystem.fold.WindowFoldPaneSplit
import com.quare.bibleplanner.android.designsystem.fold.bookEndHalf
import com.quare.bibleplanner.android.designsystem.fold.foldLayoutMinWidth
import com.quare.bibleplanner.android.designsystem.fold.rememberFoldPaneSplit
import com.quare.bibleplanner.android.designsystem.fold.rememberTabletopFold
import com.quare.bibleplanner.android.designsystem.insets.asStable
import com.quare.bibleplanner.android.designsystem.study.AiStudyBadge
import com.quare.bibleplanner.android.designsystem.study.AiStudyErrorContent
import com.quare.bibleplanner.android.designsystem.study.AiStudyGeneratingContent
import com.quare.bibleplanner.android.designsystem.study.AiStudyHeroContent
import com.quare.bibleplanner.android.designsystem.study.AiStudyTitleText
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyCardMode
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyCardUiModel
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyGenerationError
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyGenerationPhase
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyGenerationUiModel
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyRouteUiEvent
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyRouteUiState
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyTab
import software.quare.loadable.Loadable
import software.quare.loadable.isLoading
import software.quare.loadable.valueOrNull
import com.quare.bibleplanner.android.designsystem.R as DesignSystemR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DayStudyContent(
    state: DayStudyRouteUiState,
    snackbarHostState: SnackbarHostState,
    onEvent: (DayStudyRouteUiEvent) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val tabletopFold = rememberTabletopFold(minWindowWidth = foldLayoutMinWidth)
    val bookSplit = rememberFoldPaneSplit(windowWidthPx = LocalWindowInfo.current.containerSize.width)
    // Why: held above both branches, so the tab in view survives the fold moving between the two layouts.
    val pagerState = rememberPagerState(pageCount = { DayStudyTab.entries.size })
    // Why: a study that arrives after another left (a new generation) opens on its summary, not on the tab left behind.
    val hasOpenStudy = state.openStudy != null
    var hadOpenStudy by rememberSaveable { mutableStateOf(hasOpenStudy) }
    LaunchedEffect(hasOpenStudy) {
        if (hasOpenStudy && !hadOpenStudy) pagerState.scrollToPage(DayStudyTab.SUMMARY.ordinal)
        hadOpenStudy = hasOpenStudy
    }
    // Why: held above both branches too, or every posture change would open again a study that failed to open.
    val autoOpenAttempt = remember(state.card.valueOrNull()?.mode) { mutableStateOf(false) }
    if (tabletopFold != null) {
        // Why: the tabletop layout has no top bar, and still shows its messages at its own bottom.
        Box(modifier = Modifier.fillMaxSize()) {
            DayStudyPane(
                state = state,
                pagerState = pagerState,
                autoOpenAttempt = autoOpenAttempt,
                onEvent = onEvent,
                tabletopFold = tabletopFold,
                bookSplit = null,
                bookStartInset = 0.dp,
                onNavigateBack = onNavigateBack,
            )
            // Why: the app draws edge to edge, so without this the snackbar sits under the navigation bar.
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars.asStable()),
            )
        }
    } else {
        // Why: CMP-10789 crashes on unattached insets when Nav3 moves a screen between scenes.
        val contentWindowInsets = ScaffoldDefaults.contentWindowInsets.asStable()
        Scaffold(
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.bookEndHalf(
                        split = bookSplit,
                        startInset = contentWindowInsets
                            .asPaddingValues()
                            .calculateStartPadding(LocalLayoutDirection.current),
                    ),
                )
            },
            topBar = {
                TopAppBar(
                    title = {
                        DayStudyHeader(
                            passageLabel = state.passageLabel,
                            showIcon = false,
                            // Why: half a bar has no room for a title that wraps, and its height is fixed.
                            maxLines = if (bookSplit == null) Int.MAX_VALUE else 1,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(DesignSystemR.string.study_back),
                            )
                        }
                    },
                    actions = { bookSplit?.let { split -> BookTopBarEndSpacer(split) } },
                    windowInsets = TopAppBarDefaults.windowInsets.asStable(),
                )
            },
            contentWindowInsets = contentWindowInsets,
        ) { paddingValues ->
            DayStudyPane(
                state = state,
                pagerState = pagerState,
                autoOpenAttempt = autoOpenAttempt,
                onEvent = onEvent,
                tabletopFold = null,
                bookSplit = bookSplit,
                bookStartInset = paddingValues.calculateStartPadding(LocalLayoutDirection.current),
                onNavigateBack = onNavigateBack,
                modifier = Modifier.padding(paddingValues),
            )
        }
    }
}

@Composable
private fun DayStudyPane(
    state: DayStudyRouteUiState,
    pagerState: PagerState,
    autoOpenAttempt: MutableState<Boolean>,
    onEvent: (DayStudyRouteUiEvent) -> Unit,
    tabletopFold: WindowFold?,
    bookSplit: WindowFoldPaneSplit?,
    bookStartInset: Dp,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val openStudy = state.openStudy
    val generation = state.generation
    val generationError = state.generationError
    val cardState = state.card
    val mode = cardState.valueOrNull()?.mode
    /*
     * Why: a study that already exists opens at once, so the panel never asks to view what it could show; only once,
     * since a second click while it opens would open it twice, and a study that fails to open falls back to the
     * "View" hero for the user to try again instead of opening in a loop.
     */
    var hasTriedAutoOpen by autoOpenAttempt
    LaunchedEffect(mode, openStudy != null, generation != null, generationError, state.isOpeningStudy) {
        val isIdle = openStudy == null && generation == null && generationError == null && !state.isOpeningStudy
        if (isIdle && mode == DayStudyCardMode.VIEW && !hasTriedAutoOpen) {
            hasTriedAutoOpen = true
            onEvent(DayStudyRouteUiEvent.OnCardClick)
        }
    }
    val isAutoOpening = mode == DayStudyCardMode.VIEW && (state.isOpeningStudy || !hasTriedAutoOpen)
    val isHeroShown = cardState is Loadable.Loaded && !isAutoOpening
    // Why: everything but an open study, which the two layouts place differently.
    val pendingContent: @Composable () -> Unit = {
        when {
            generation != null -> DayStudyGeneratingContent(generation = generation)

            generationError != null -> AiStudyErrorContent(
                isOffline = generationError == DayStudyGenerationError.OFFLINE,
                onRetryClick = { onEvent(DayStudyRouteUiEvent.OnRetryClick) },
                modifier = Modifier.fillMaxSize(),
            )

            // Why: a study that exists opens by itself (the effect above), so the skeleton stays while it does.
            cardState is Loadable.Loaded && isHeroShown -> DayStudyHeroContent(
                card = cardState.value,
                isOpening = state.isOpeningStudy,
                onClick = { onEvent(DayStudyRouteUiEvent.OnCardClick) },
            )

            else -> DayStudySkeleton()
        }
    }
    // Why: a new generation replaces the study in view, so its progress shows instead of the study it replaces.
    val shownStudy = openStudy.takeIf { generation == null }
    val onAskAiClick = { onEvent(DayStudyRouteUiEvent.OnAskAiClick) }
    val onReportClick = { tab: DayStudyTab -> onEvent(DayStudyRouteUiEvent.OnReportClick(tab)) }
    if (tabletopFold != null) {
        DayStudyTabletopContent(
            fold = tabletopFold,
            passageLabel = state.passageLabel,
            openStudy = shownStudy,
            pagerState = pagerState,
            // Why: a study on its way has nothing to touch, so it is read above; an error or an offer has a button.
            isPendingRead = generation != null || (generationError == null && !isHeroShown),
            pendingContent = pendingContent,
            reportedTabs = state.reportedTabs,
            onAskAiClick = onAskAiClick,
            onReportClick = onReportClick,
            onNavigateBack = onNavigateBack,
        )
        return
    }
    if (bookSplit != null) {
        DayStudyBookContent(
            split = bookSplit,
            startInset = bookStartInset,
            openStudy = shownStudy,
            pagerState = pagerState,
            pendingContent = pendingContent,
            reportedTabs = state.reportedTabs,
            onAskAiClick = onAskAiClick,
            onReportClick = onReportClick,
            modifier = modifier,
        )
        return
    }
    Box(modifier = modifier.fillMaxSize()) {
        if (shownStudy != null) {
            DayStudyTabbedContent(
                study = shownStudy,
                pagerState = pagerState,
                reportedTabs = state.reportedTabs,
                onAskAiClick = onAskAiClick,
                onReportClick = onReportClick,
            )
        } else {
            pendingContent()
        }
    }
}

@Composable
private fun DayStudyGeneratingContent(generation: DayStudyGenerationUiModel) {
    AiStudyGeneratingContent(
        subtitle = stringResource(R.string.day_study_generating_subtitle),
        phases = DayStudyGenerationPhase.entries.map { phase -> stringResource(phase.toTitleRes()) },
        currentPhaseIndex = generation.currentPhaseIndex,
    )
}

@StringRes
private fun DayStudyGenerationPhase.toTitleRes(): Int = when (this) {
    DayStudyGenerationPhase.READING -> R.string.day_study_phase_reading
    DayStudyGenerationPhase.CHAPTERS -> R.string.day_study_phase_chapters
    DayStudyGenerationPhase.CONTEXT -> R.string.day_study_phase_context
    DayStudyGenerationPhase.QUESTIONS -> R.string.day_study_phase_questions
}

@Composable
private fun DayStudyHeroContent(
    card: DayStudyCardUiModel,
    isOpening: Boolean,
    onClick: () -> Unit,
) {
    val isLocked = card.mode == DayStudyCardMode.LOCKED
    AiStudyHeroContent(
        icon = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.AutoAwesome,
        title = stringResource(R.string.day_study_title),
        subtitle = card.toSubtitle(),
        buttonIcon = if (isLocked) Icons.Rounded.LockOpen else Icons.Rounded.AutoAwesome,
        buttonLabel = stringResource(card.toButtonLabelRes()),
        isLoading = isOpening,
        onClick = onClick,
        modifier = Modifier.fillMaxSize(),
        badge = { DayStudyCardBadge(card) },
    )
}

@Composable
private fun DayStudyCardUiModel.toSubtitle(): String = when (mode) {
    null, DayStudyCardMode.GENERATE -> stringResource(
        if (isPro) R.string.day_study_generate_hint_pro else R.string.day_study_generate_hint,
    )

    DayStudyCardMode.VIEW -> stringResource(R.string.day_study_view_hint)

    DayStudyCardMode.LOCKED -> stringResource(
        R.string.day_study_exhausted_subtitle,
        quota.valueOrNull()?.freeLimit ?: 0,
    )
}

@StringRes
private fun DayStudyCardUiModel.toButtonLabelRes(): Int = when (mode) {
    null, DayStudyCardMode.GENERATE -> R.string.day_study_generate

    DayStudyCardMode.VIEW -> R.string.day_study_view

    DayStudyCardMode.LOCKED -> if (isRewardedUnlockOffered) {
        DesignSystemR.string.study_unlock
    } else {
        R.string.day_study_subscribe
    }
}

@Composable
private fun DayStudyCardBadge(card: DayStudyCardUiModel) {
    val mode = card.mode ?: return
    val isGenerated = mode == DayStudyCardMode.VIEW
    val isProBadge = card.isPro || mode == DayStudyCardMode.LOCKED
    if (!isGenerated && !isProBadge && card.quota.isLoading()) {
        Box(
            modifier = Modifier
                .width(44.dp)
                .height(18.dp)
                .background(
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    shape = CircleShape,
                ),
        )
        return
    }
    val remainingFree = card.quota.valueOrNull()?.remainingFree ?: 0
    val text = when {
        isGenerated -> stringResource(R.string.day_study_generated)
        isProBadge -> stringResource(R.string.day_study_pro_badge)
        remainingFree > 0 -> stringResource(R.string.day_study_quota_free, remainingFree)
        else -> return
    }
    AiStudyBadge(text = text)
}

@Composable
internal fun DayStudyHeader(
    passageLabel: String?,
    showIcon: Boolean,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
) {
    Column(modifier = modifier) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showIcon) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            AiStudyTitleText(
                text = stringResource(R.string.day_study_title),
                maxLines = maxLines,
            )
        }
        passageLabel?.let { label ->
            Text(
                text = label,
                modifier = Modifier.padding(start = if (showIcon) 30.dp else 0.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                overflow = TextOverflow.Ellipsis,
                maxLines = maxLines,
            )
        }
    }
}
