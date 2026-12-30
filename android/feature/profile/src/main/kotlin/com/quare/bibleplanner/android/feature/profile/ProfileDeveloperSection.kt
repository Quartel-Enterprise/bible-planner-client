package com.quare.bibleplanner.android.feature.profile

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import com.quare.bibleplanner.android.navigation.LocalProfilePanelRoute
import com.quare.bibleplanner.core.model.route.TesterToolsNavRoute
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileUiEvent

// Why: only a debug build that signs in to a test account shows it, so nobody who uses the app ever sees this section.
@Composable
internal fun ProfileDeveloperSection(onEvent: (ProfileUiEvent) -> Unit) {
    ProfileMenuSection(title = stringResource(R.string.profile_developer_section)) {
        ProfileMenuItem(
            title = stringResource(R.string.profile_tester_tools_option),
            icon = rememberVectorPainter(Icons.Default.BugReport),
            subtitle = stringResource(R.string.profile_tester_tools_option_subtitle),
            onClick = { onEvent(ProfileUiEvent.OnTesterToolsClick) },
            isSelected = LocalProfilePanelRoute.current == TesterToolsNavRoute,
        )
    }
}
