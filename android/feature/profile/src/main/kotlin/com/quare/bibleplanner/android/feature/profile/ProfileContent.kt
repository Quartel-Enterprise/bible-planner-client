package com.quare.bibleplanner.android.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.fold.FoldColumnSplit
import com.quare.bibleplanner.android.designsystem.fold.foldLayoutMinWidth
import com.quare.bibleplanner.android.designsystem.fold.rememberFoldPaneSplit
import com.quare.bibleplanner.android.designsystem.fold.rememberTabletopFold
import com.quare.bibleplanner.android.designsystem.fold.toColumnSplit
import com.quare.bibleplanner.android.designsystem.list.KeepListPlaceEffect
import com.quare.bibleplanner.android.designsystem.list.ListSectionTops
import com.quare.bibleplanner.android.designsystem.list.rememberListPlaceKeeper
import com.quare.bibleplanner.android.designsystem.transition.TransitionScopes
import com.quare.bibleplanner.android.navigation.LocalProfilePanelRoute
import com.quare.bibleplanner.core.model.route.AccountDetailsNavRoute
import com.quare.bibleplanner.core.model.route.TesterToolsNavRoute
import com.quare.bibleplanner.feature.profile.domain.model.AccountStatusModel
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileOptionItemType
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileUiEvent
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileUiState
import software.quare.loadable.valueOrNull
import kotlin.math.roundToInt

/*
 * Why: two columns only from 840dp, the rule Plans and Books follow, so a 600dp window (a tablet upright, an
 * unfolded phone upright) keeps one column that is capped instead of stretching its rows.
 */
private val twoColumnsMinWidth = 840.dp
private val singleColumnMaxWidth = 640.dp
private val twoColumnsMaxWidth = 1040.dp
private val foldColumnMinWidth = 280.dp
private val screenPadding = 16.dp
private const val SINGLE_COLUMN_LAYOUT = "single_column"
private const val TWO_COLUMNS_LAYOUT = "two_columns"
private const val FOLD_COLUMNS_LAYOUT = "fold_columns"
private const val ACCOUNT_KEY = "account"
private const val ANNOTATIONS_KEY = "annotations"
private const val PRO_AND_DONATE_KEY = "pro_and_donate"
private const val PREFERENCES_KEY = "preferences"
private const val SUPPORT_KEY = "support"
private const val APP_KEY = "app"
private const val SOCIAL_KEY = "social"
private const val ACCOUNT_DATA_KEY = "account_data"
private const val DEVELOPER_KEY = "developer"
private const val LOGOUT_KEY = "logout"
private const val FOOTER_KEY = "footer"

@Composable
internal fun ProfileContent(
    state: ProfileUiState,
    transitionScopes: TransitionScopes?,
    hostedTabBarHeight: Dp,
    onEvent: (ProfileUiEvent) -> Unit,
) {
    Scaffold(
        // Why: in landscape a side display cutout would otherwise cover the cards.
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.union(WindowInsets.displayCutout),
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        val tabletopFold = rememberTabletopFold(minWindowWidth = foldLayoutMinWidth)
        var topInWindow by remember { mutableIntStateOf(0) }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coordinates -> topInWindow = coordinates.positionInWindow().y.roundToInt() },
        ) {
            // Why: the rule is about the window, so a phone on its side splits even though the rail narrows the tab.
            val density = LocalDensity.current
            val windowWidth = with(density) {
                LocalWindowInfo.current.containerSize.width
                    .toDp()
            }
            // Why: beside the panel of an open preference the tab is one narrow pane, whatever the window's width.
            val isTwoColumns = windowWidth >= twoColumnsMinWidth && LocalProfilePanelRoute.current == null
            val contentMaxWidth = if (isTwoColumns) twoColumnsMaxWidth else singleColumnMaxWidth
            val availableWidth = maxWidth - screenPadding * 2
            val startInset = innerPadding.calculateStartPadding(layoutDirection)
            /*
             * Why: with a vertical fold the first column ends at the hinge and the second starts after it. The split
             * is measured from the window's start edge and the tab starts after the rail, which is the window's width
             * less the tab's own.
             */
            val foldSplit = rememberFoldPaneSplit(windowWidthPx = LocalWindowInfo.current.containerSize.width)
                ?.takeIf { isTwoColumns }
                ?.toColumnSplit(
                    startOffset = windowWidth - maxWidth + startInset + screenPadding,
                    columnSpacing = profileSectionSpacing,
                    startColumnMinWidth = foldColumnMinWidth,
                )
            val centeringPadding = if (foldSplit == null) {
                ((availableWidth - availableWidth.coerceAtMost(contentMaxWidth)) / 2).coerceAtLeast(0.dp)
            } else {
                0.dp
            }
            val listState = rememberLazyListState()
            val sectionTops = remember { ListSectionTops() }
            val placeKeeper = rememberListPlaceKeeper(
                listState = listState,
                sectionTops = sectionTops,
            )
            val openPanelRoute = LocalProfilePanelRoute.current
            // Why: beside an open preference the tab is one narrow pane, which has no room for two halves of columns.
            if (tabletopFold != null && openPanelRoute == null) {
                ProfileTabletopLayout(
                    state = state,
                    transitionScopes = transitionScopes,
                    foldTop = with(density) { (tabletopFold.bounds.top - topInWindow).coerceAtLeast(0).toDp() },
                    foldBottom = with(density) { (tabletopFold.bounds.bottom - topInWindow).coerceAtLeast(0).toDp() },
                    contentPadding = PaddingValues(
                        start = startInset + screenPadding,
                        top = innerPadding.calculateTopPadding() + screenPadding,
                        end = innerPadding.calculateEndPadding(layoutDirection) + screenPadding,
                        bottom = innerPadding.calculateBottomPadding() + hostedTabBarHeight + screenPadding,
                    ),
                    onEvent = onEvent,
                )
                return@BoxWithConstraints
            }
            val items: LazyListScope.() -> Unit = {
                if (isTwoColumns) {
                    profileTwoColumnItems(
                        state = state,
                        transitionScopes = transitionScopes,
                        foldSplit = foldSplit,
                        sectionTops = sectionTops,
                        onEvent = onEvent,
                    )
                } else {
                    profileTopItems(
                        state = state,
                        transitionScopes = transitionScopes,
                        onEvent = onEvent,
                    )
                    profileSingleColumnItems(
                        state = state,
                        transitionScopes = transitionScopes,
                        onEvent = onEvent,
                    )
                }
            }
            KeepListPlaceEffect(
                layoutName = when {
                    !isTwoColumns -> SINGLE_COLUMN_LAYOUT
                    foldSplit == null -> TWO_COLUMNS_LAYOUT
                    else -> FOLD_COLUMNS_LAYOUT
                },
                keeper = placeKeeper,
                listState = listState,
                sectionTops = sectionTops,
                /*
                 * Why: opening the panel turns two columns into one, and the list goes to what was just picked there:
                 * the account card, the developer section or the preferences.
                 */
                pickedKey = when (openPanelRoute) {
                    null -> null
                    AccountDetailsNavRoute -> ACCOUNT_KEY
                    TesterToolsNavRoute -> DEVELOPER_KEY
                    else -> PREFERENCES_KEY
                },
                content = items,
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                /*
                 * Why: the insets go into the content padding instead of around the list, so the profile scrolls
                 * under the status bar edge to edge and its first and last rows still clear the system bars.
                 */
                contentPadding = PaddingValues(
                    start = startInset + screenPadding + centeringPadding,
                    top = innerPadding.calculateTopPadding() + screenPadding,
                    end = innerPadding.calculateEndPadding(layoutDirection) + screenPadding + centeringPadding,
                    // Why: the profile scrolls under the main screen's bar, so its last row clears it while it shows.
                    bottom = innerPadding.calculateBottomPadding() + hostedTabBarHeight + screenPadding,
                ),
                verticalArrangement = Arrangement.spacedBy(profileSectionSpacing),
                content = items,
            )
        }
    }
}

private fun LazyListScope.profileTopItems(
    state: ProfileUiState,
    transitionScopes: TransitionScopes?,
    onEvent: (ProfileUiEvent) -> Unit,
) {
    item(key = ACCOUNT_KEY) {
        ProfileAccountCard(
            accountStatusModel = state.accountStatusModel,
            isEditLabelAllowed = true,
            onEvent = onEvent,
        )
    }
    item(key = ANNOTATIONS_KEY) {
        ProfileAnnotationsCard(
            summary = state.annotationsSummary,
            onClick = { onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.ANNOTATIONS)) },
        )
    }
    item(key = PRO_AND_DONATE_KEY) {
        ProfileProAndDonateSection(
            state = state,
            transitionScopes = transitionScopes,
            onEvent = onEvent,
        )
    }
}

private fun LazyListScope.profileSingleColumnItems(
    state: ProfileUiState,
    transitionScopes: TransitionScopes?,
    onEvent: (ProfileUiEvent) -> Unit,
) {
    val isLoggedIn = state.accountStatusModel is AccountStatusModel.LoggedIn
    item(key = PREFERENCES_KEY) {
        ProfilePreferencesSection(
            state = state,
            onEvent = onEvent,
        )
    }
    item(key = SUPPORT_KEY) {
        ProfileSupportSection(
            state = state,
            onEvent = onEvent,
        )
    }
    item(key = APP_KEY) {
        ProfileAppSection(
            state = state,
            transitionScopes = transitionScopes,
            onEvent = onEvent,
        )
    }
    if (state.isInstagramLinkVisible.valueOrNull() == true) {
        item(key = SOCIAL_KEY) { ProfileSocialSection(onEvent = onEvent) }
    }
    item(key = ACCOUNT_DATA_KEY) {
        ProfileAccountDataSection(
            isLoggedIn = isLoggedIn,
            onEvent = onEvent,
        )
    }
    if (state.isTesterToolsRowVisible) {
        item(key = DEVELOPER_KEY) { ProfileDeveloperSection(onEvent = onEvent) }
    }
    if (isLoggedIn) {
        item(key = LOGOUT_KEY) { ProfileLogoutButton(onClick = { onEvent(ProfileUiEvent.OnLogoutClick) }) }
    }
    item(key = FOOTER_KEY) {
        ProfileFooterColumn(
            state = state,
            onEvent = onEvent,
        )
    }
}

/*
 * Why: who you are runs across the top, then what you set up is on one side and everything about the app and the
 * account's data on the other. At a vertical hinge the account stays in the first column and the footer in the second,
 * so neither lies across the fold.
 */
private fun LazyListScope.profileTwoColumnItems(
    state: ProfileUiState,
    transitionScopes: TransitionScopes?,
    foldSplit: FoldColumnSplit?,
    sectionTops: ListSectionTops,
    onEvent: (ProfileUiEvent) -> Unit,
) {
    val isLoggedIn = state.accountStatusModel is AccountStatusModel.LoggedIn
    if (foldSplit == null) {
        item(key = ACCOUNT_KEY) {
            ProfileAccountCard(
                accountStatusModel = state.accountStatusModel,
                isEditLabelAllowed = true,
                onEvent = onEvent,
            )
        }
    }
    val startSections = listOfNotNull(
        ProfileColumnSection(key = ACCOUNT_KEY) {
            ProfileAccountCard(
                accountStatusModel = state.accountStatusModel,
                isEditLabelAllowed = false,
                onEvent = onEvent,
            )
        }.takeIf { foldSplit != null },
        ProfileColumnSection(key = ANNOTATIONS_KEY) {
            ProfileAnnotationsCard(
                summary = state.annotationsSummary,
                onClick = { onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.ANNOTATIONS)) },
            )
        },
        ProfileColumnSection(key = PRO_AND_DONATE_KEY) {
            ProfileProAndDonateSection(
                state = state,
                transitionScopes = transitionScopes,
                onEvent = onEvent,
            )
        },
        ProfileColumnSection(key = PREFERENCES_KEY) {
            ProfilePreferencesSection(
                state = state,
                onEvent = onEvent,
            )
        },
    )
    val endSections = listOfNotNull(
        ProfileColumnSection(key = SUPPORT_KEY) {
            ProfileSupportSection(
                state = state,
                onEvent = onEvent,
            )
        },
        ProfileColumnSection(key = APP_KEY) {
            ProfileAppSection(
                state = state,
                transitionScopes = transitionScopes,
                onEvent = onEvent,
            )
        },
        ProfileColumnSection(
            key = SOCIAL_KEY,
            isShown = state.isInstagramLinkVisible.valueOrNull() == true,
        ) {
            ProfileSocialSection(onEvent = onEvent)
        },
        ProfileColumnSection(key = ACCOUNT_DATA_KEY) {
            ProfileAccountDataSection(
                isLoggedIn = isLoggedIn,
                onEvent = onEvent,
            )
        },
        ProfileColumnSection(
            key = DEVELOPER_KEY,
            isShown = state.isTesterToolsRowVisible,
        ) {
            ProfileDeveloperSection(onEvent = onEvent)
        },
        ProfileColumnSection(
            key = LOGOUT_KEY,
            isShown = isLoggedIn,
        ) {
            ProfileLogoutButton(onClick = { onEvent(ProfileUiEvent.OnLogoutClick) })
        },
        ProfileColumnSection(key = FOOTER_KEY) {
            ProfileFooterColumn(
                state = state,
                onEvent = onEvent,
            )
        }.takeIf { foldSplit != null },
    )
    // Why: the columns are one item that holds the single column's, so the list finds each of them in either layout.
    item(key = (startSections + endSections).mapTo(ArrayList(), ProfileColumnSection::key)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(foldSplit?.gap ?: profileSectionSpacing),
        ) {
            ProfileSectionsColumn(
                sections = startSections,
                sectionTops = sectionTops,
                isLeading = true,
                modifier = if (foldSplit == null) Modifier.weight(1f) else Modifier.width(foldSplit.startColumnWidth),
            )
            ProfileSectionsColumn(
                sections = endSections,
                sectionTops = sectionTops,
                isLeading = false,
                modifier = Modifier.weight(1f),
            )
        }
    }
    if (foldSplit == null) {
        item(key = FOOTER_KEY) {
            ProfileFooterColumn(
                state = state,
                onEvent = onEvent,
            )
        }
    }
}
