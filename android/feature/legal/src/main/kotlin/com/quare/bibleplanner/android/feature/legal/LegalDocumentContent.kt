package com.quare.bibleplanner.android.feature.legal

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.core.model.legal.LegalPage
import com.quare.bibleplanner.feature.legal.presentation.model.LegalDocumentUiAction
import com.quare.bibleplanner.feature.legal.presentation.model.LegalDocumentUiEvent
import com.quare.bibleplanner.feature.legal.presentation.model.LegalDocumentUiState
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LegalDocumentContent(
    uiState: LegalDocumentUiState,
    // Why: the links to a section of this very text, which scroll it there.
    sectionScrolls: Flow<LegalDocumentUiAction.ScrollToSection>,
    onEvent: (LegalDocumentUiEvent) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                // Why: the page's name in the app's language, there before the text; the text's own may be in English.
                title = { Text(text = stringResource(uiState.page.toTitle())) },
                navigationIcon = {
                    IconButton(onClick = { onEvent(LegalDocumentUiEvent.OnBackClicked) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.legal_back),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        val document = uiState.document
        val contentPadding = paddingValues.toContentPadding()
        when {
            document != null -> LegalDocumentList(
                document = document,
                focusedBlockIndex = uiState.focusedBlockIndex,
                sectionScrolls = sectionScrolls,
                contentPadding = contentPadding,
                onLinkClick = { link -> onEvent(LegalDocumentUiEvent.OnLinkClicked(link)) },
            )

            uiState.showsLoadFailed -> LegalLoadFailedBox(
                contentPadding = contentPadding,
                onRetryClick = { onEvent(LegalDocumentUiEvent.OnRetryClicked) },
            )

            else -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(contentPadding),
                contentAlignment = Alignment.TopCenter,
            ) {
                LegalDocumentSkeleton(modifier = Modifier.legalTextColumn())
            }
        }
    }
}

@Composable
private fun PaddingValues.toContentPadding(): PaddingValues {
    val layoutDirection = LocalLayoutDirection.current
    return PaddingValues(
        start = 16.dp + calculateStartPadding(layoutDirection),
        top = 8.dp + calculateTopPadding(),
        end = 16.dp + calculateEndPadding(layoutDirection),
        bottom = 32.dp + calculateBottomPadding(),
    )
}

@StringRes
private fun LegalPage.toTitle(): Int = when (this) {
    LegalPage.PRIVACY_POLICY -> R.string.legal_privacy_policy
    LegalPage.TERMS_OF_SERVICE -> R.string.legal_terms_of_service
}
