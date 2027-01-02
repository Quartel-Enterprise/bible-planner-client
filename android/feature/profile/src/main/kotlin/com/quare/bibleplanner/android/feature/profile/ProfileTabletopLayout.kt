package com.quare.bibleplanner.android.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.transition.TransitionScopes
import com.quare.bibleplanner.feature.profile.domain.model.AccountStatusModel
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileOptionItemType
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileUiEvent
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileUiState
import software.quare.loadable.valueOrNull

private val halfSpacing = 16.dp

/*
 * Why: on a foldable standing like a laptop the upright half is for reading (who you are, your annotations, Pro and
 * support) and the half lying flat is for touching (the preferences, the app and the account's data), with nothing
 * across the hinge. Each half scrolls on its own, so what doesn't fit one never spills into the other.
 */
@Composable
internal fun ProfileTabletopLayout(
    state: ProfileUiState,
    transitionScopes: TransitionScopes?,
    foldTop: Dp,
    foldBottom: Dp,
    contentPadding: PaddingValues,
    onEvent: (ProfileUiEvent) -> Unit,
) {
    val layoutDirection = LocalLayoutDirection.current
    val isLoggedIn = state.accountStatusModel is AccountStatusModel.LoggedIn
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = contentPadding.calculateStartPadding(layoutDirection),
                end = contentPadding.calculateEndPadding(layoutDirection),
            ),
    ) {
        ProfileHalfRow(
            modifier = Modifier.height(foldTop),
            contentPadding = PaddingValues(
                top = contentPadding.calculateTopPadding(),
                bottom = halfSpacing,
            ),
            start = {
                ProfileAccountCard(
                    accountStatusModel = state.accountStatusModel,
                    isEditLabelAllowed = false,
                    onEvent = onEvent,
                )
                ProfileAnnotationsCard(
                    summary = state.annotationsSummary,
                    onClick = { onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.ANNOTATIONS)) },
                )
            },
            end = {
                ProfileProAndDonateSection(
                    state = state,
                    transitionScopes = transitionScopes,
                    onEvent = onEvent,
                )
                ProfileSupportSection(
                    state = state,
                    onEvent = onEvent,
                )
            },
        )
        Spacer(modifier = Modifier.height((foldBottom - foldTop).coerceAtLeast(0.dp)))
        ProfileHalfRow(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                top = halfSpacing,
                bottom = contentPadding.calculateBottomPadding(),
            ),
            start = {
                ProfilePreferencesSection(
                    state = state,
                    onEvent = onEvent,
                )
            },
            end = {
                ProfileAppSection(
                    state = state,
                    transitionScopes = transitionScopes,
                    onEvent = onEvent,
                )
                if (state.isInstagramLinkVisible.valueOrNull() == true) {
                    ProfileSocialSection(onEvent = onEvent)
                }
                ProfileAccountDataSection(
                    isLoggedIn = isLoggedIn,
                    onEvent = onEvent,
                )
                if (state.isTesterToolsRowVisible) {
                    ProfileDeveloperSection(onEvent = onEvent)
                }
                if (isLoggedIn) {
                    ProfileLogoutButton(onClick = { onEvent(ProfileUiEvent.OnLogoutClick) })
                }
                ProfileFooterColumn(
                    state = state,
                    onEvent = onEvent,
                )
            },
        )
    }
}

@Composable
private fun ProfileHalfRow(
    modifier: Modifier,
    contentPadding: PaddingValues,
    start: @Composable ColumnScope.() -> Unit,
    end: @Composable ColumnScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(halfSpacing),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(halfSpacing),
            content = start,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(halfSpacing),
            content = end,
        )
    }
}
