package com.quare.bibleplanner.android.feature.chapterstudy

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.quare.bibleplanner.android.designsystem.fold.BookHalvesLayout
import com.quare.bibleplanner.android.designsystem.fold.BookTopBarEndSpacer
import com.quare.bibleplanner.android.designsystem.fold.foldLayoutMinWidth
import com.quare.bibleplanner.android.designsystem.fold.rememberFoldPaneSplit
import com.quare.bibleplanner.android.designsystem.fold.rememberTabletopFold
import com.quare.bibleplanner.android.designsystem.insets.asStable
import com.quare.bibleplanner.android.designsystem.study.AiStudyBadge
import com.quare.bibleplanner.android.designsystem.study.AiStudyErrorContent
import com.quare.bibleplanner.android.designsystem.study.AiStudyGeneratingContent
import com.quare.bibleplanner.android.designsystem.study.AiStudyHeroContent
import com.quare.bibleplanner.android.designsystem.study.AiStudyTitleText
import com.quare.bibleplanner.core.books.util.getVerseReferenceLabel
import com.quare.bibleplanner.feature.chapterstudy.presentation.model.ChapterStudyContentUiState
import com.quare.bibleplanner.feature.chapterstudy.presentation.model.ChapterStudyHeroUiModel
import com.quare.bibleplanner.feature.chapterstudy.presentation.model.ChapterStudyUiEvent
import com.quare.bibleplanner.feature.chapterstudy.presentation.model.ChapterStudyUiState
import com.quare.bibleplanner.android.designsystem.R as DesignSystemR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChapterStudyContent(
    state: ChapterStudyUiState,
    isBesideReader: Boolean,
    onEvent: (ChapterStudyUiEvent) -> Unit,
    onNavigateBack: () -> Unit,
) {
    val chapterLabel = getVerseReferenceLabel(
        bookId = state.bookId,
        chapterNumber = state.chapterNumber,
        verseNumbers = emptyList(),
    )
    val tabletopFold = rememberTabletopFold(minWindowWidth = foldLayoutMinWidth)
    if (tabletopFold != null && !isBesideReader) {
        ChapterStudyTabletopContent(
            fold = tabletopFold,
            state = state,
            chapterLabel = chapterLabel,
            onEvent = onEvent,
            onNavigateBack = onNavigateBack,
        )
        return
    }
    // Why: beside the reader the study is already in one half, the other being the reader's.
    val bookSplit = rememberFoldPaneSplit(windowWidthPx = LocalWindowInfo.current.containerSize.width)
        ?.takeUnless { isBesideReader }
    // Why: CMP-10789 crashes on unattached insets when Nav3 moves a screen between scenes.
    Scaffold(
        topBar = {
            // Why: beside the reader the chapter is already in sight and back leaves both panes.
            if (!isBesideReader) {
                TopAppBar(
                    title = {
                        // Why: half a bar has no room for a title that wraps, and its height is fixed.
                        val titleMaxLines = if (bookSplit == null) Int.MAX_VALUE else 1
                        Column {
                            AiStudyTitleText(
                                text = stringResource(R.string.chapter_study_title),
                                maxLines = titleMaxLines,
                            )
                            Text(
                                text = chapterLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                overflow = TextOverflow.Ellipsis,
                                maxLines = titleMaxLines,
                            )
                        }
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
            }
        },
        floatingActionButton = {
            if (state.content is ChapterStudyContentUiState.Loaded) {
                ChapterStudyChatButton(
                    isTonal = isBesideReader,
                    onClick = { onEvent(ChapterStudyUiEvent.OnAskAiClick) },
                )
            }
        },
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.asStable(),
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize(),
        ) {
            val loaded = state.content as? ChapterStudyContentUiState.Loaded
            if (bookSplit == null) {
                ChapterStudyStateContent(
                    state = state,
                    chapterLabel = chapterLabel,
                    onEvent = onEvent,
                )
            } else {
                BookHalvesLayout(
                    split = bookSplit,
                    startInset = paddingValues.calculateStartPadding(LocalLayoutDirection.current),
                    end = {
                        loaded?.let { content ->
                            ChapterStudyBookSectionsColumn(
                                state = state,
                                content = content,
                                onEvent = onEvent,
                            )
                        }
                    },
                ) {
                    if (loaded == null) {
                        ChapterStudyStateContent(
                            state = state,
                            chapterLabel = chapterLabel,
                            onEvent = onEvent,
                        )
                    } else {
                        ChapterStudyBookLeadColumn(study = loaded.study)
                    }
                }
            }
        }
    }
}

@Composable
internal fun ChapterStudyChatButton(
    isTonal: Boolean,
    onClick: () -> Unit,
) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Forum,
                contentDescription = null,
            )
        },
        text = { Text(text = stringResource(R.string.chapter_study_chat)) },
        // Why: beside the reader its read pill is the one filled action, so this one steps down to tonal.
        containerColor = if (isTonal) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.primary
        },
        contentColor = if (isTonal) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onPrimary
        },
    )
}

@Composable
internal fun ChapterStudyStateContent(
    state: ChapterStudyUiState,
    chapterLabel: String,
    onEvent: (ChapterStudyUiEvent) -> Unit,
) {
    when (val content = state.content) {
        ChapterStudyContentUiState.Loading -> ChapterStudySkeleton()

        is ChapterStudyContentUiState.NotGenerated -> ChapterStudyHeroContent(
            hero = content.hero,
            isStarting = content.isStarting,
            onClick = { onEvent(ChapterStudyUiEvent.OnGenerateClick) },
        )

        is ChapterStudyContentUiState.Generating -> AiStudyGeneratingContent(
            subtitle = stringResource(R.string.chapter_study_generating_subtitle, chapterLabel),
            phases = listOf(
                stringResource(R.string.chapter_study_phase_reading, chapterLabel),
                stringResource(R.string.chapter_study_phase_summary),
                stringResource(R.string.chapter_study_phase_context),
                stringResource(R.string.chapter_study_phase_questions),
            ),
            currentPhaseIndex = content.currentPhaseIndex,
        )

        is ChapterStudyContentUiState.Failed -> AiStudyErrorContent(
            isOffline = content.isOffline,
            onRetryClick = { onEvent(ChapterStudyUiEvent.OnRetryClick) },
            modifier = Modifier.fillMaxSize(),
        )

        is ChapterStudyContentUiState.Loaded -> ChapterStudyLoadedContent(
            state = state,
            content = content,
            onEvent = onEvent,
        )
    }
}

@Composable
private fun ChapterStudyHeroContent(
    hero: ChapterStudyHeroUiModel,
    isStarting: Boolean,
    onClick: () -> Unit,
) {
    AiStudyHeroContent(
        icon = if (hero.isLocked) Icons.Rounded.Lock else Icons.Rounded.AutoAwesome,
        title = stringResource(R.string.chapter_study_hero_title),
        subtitle = when {
            hero.isLocked -> stringResource(R.string.chapter_study_exhausted_subtitle, hero.quota?.freeLimit ?: 0)
            hero.isPro -> stringResource(R.string.chapter_study_generate_hint_pro)
            else -> stringResource(R.string.chapter_study_generate_hint)
        },
        buttonIcon = if (hero.isLocked) Icons.Rounded.LockOpen else Icons.Rounded.AutoAwesome,
        buttonLabel = stringResource(
            when {
                !hero.isLocked -> R.string.chapter_study_generate
                hero.isRewardedUnlockOffered -> DesignSystemR.string.study_unlock
                else -> R.string.chapter_study_subscribe
            },
        ),
        isLoading = isStarting,
        onClick = onClick,
        modifier = Modifier.fillMaxSize(),
        badge = { ChapterStudyHeroBadge(hero) },
    )
}

@Composable
private fun ChapterStudyHeroBadge(hero: ChapterStudyHeroUiModel) {
    val freeLeft = hero.quota
        ?.takeUnless { quota -> quota.isUnlocked }
        ?.remainingFree
        ?.takeIf { remaining -> remaining > 0 }
    when {
        hero.isPro || hero.isLocked -> AiStudyBadge(text = stringResource(R.string.chapter_study_pro_badge))
        freeLeft != null -> AiStudyBadge(text = stringResource(R.string.chapter_study_quota_free, freeLeft))
    }
}
