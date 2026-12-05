package com.quare.bibleplanner.android.feature.accountdetails

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.avatar.ProfileAvatarImage
import com.quare.bibleplanner.core.profile.domain.model.UserProfile
import com.quare.bibleplanner.core.profile.domain.model.displayNameOrNull
import com.quare.bibleplanner.core.profile.domain.model.photoBytes
import com.quare.bibleplanner.core.profile.domain.model.photoUrl
import software.quare.loadable.Loadable
import com.quare.bibleplanner.android.designsystem.R as DesignSystemR

private val avatarSize = 56.dp

@Composable
internal fun AccountIdentityHeader(profile: Loadable<UserProfile?>) {
    when (profile) {
        Loadable.Loading -> AccountIdentitySkeleton()
        is Loadable.Loaded -> profile.value?.let { loadedProfile -> LoadedAccountIdentityHeader(loadedProfile) }
    }
}

@Composable
private fun LoadedAccountIdentityHeader(profile: UserProfile) {
    AccountIdentityRow(
        // Why: read as one line, name then e-mail, instead of stopping on the photo and each text.
        modifier = Modifier.semantics(mergeDescendants = true) {},
        avatar = {
            ProfileAvatarImage(
                photoUrl = profile.avatar.photoUrl,
                photoBytes = profile.avatar.photoBytes,
                displayName = profile.displayName,
                size = avatarSize,
                // Why: the initials of an account without a photo would be read out before the name they stand for.
                modifier = Modifier.clearAndSetSemantics {},
            )
        },
        texts = {
            Text(
                text =
                    profile.displayNameOrNull ?: stringResource(DesignSystemR.string.account_no_name),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = profile.email,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
    )
}

@Composable
private fun AccountIdentitySkeleton() {
    AccountIdentityRow(
        modifier = Modifier.clearAndSetSemantics {},
        avatar = { PlaceholderBox(modifier = Modifier.size(avatarSize)) },
        texts = {
            PlaceholderBox(modifier = Modifier.fillMaxWidth(0.5f).height(18.dp))
            PlaceholderBox(modifier = Modifier.fillMaxWidth(0.7f).height(14.dp))
        },
    )
}

@Composable
private fun AccountIdentityRow(
    modifier: Modifier,
    avatar: @Composable () -> Unit,
    texts: @Composable () -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        avatar()
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            texts()
        }
    }
}
