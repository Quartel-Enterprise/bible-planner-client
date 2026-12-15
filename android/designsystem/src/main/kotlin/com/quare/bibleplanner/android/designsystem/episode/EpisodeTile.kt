package com.quare.bibleplanner.android.designsystem.episode

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private const val FULL_PERCENT = 100f
private const val LOCK_SCRIM_ALPHA = 0.45f
private const val PROGRESS_TRACK_ALPHA = 0.25f
private val sealSize = 32.dp
private val badgeSize = 20.dp
private val badgePadding = 6.dp
private val progressHeight = 3.dp

/*
 * Why: decorative, so it says nothing to a screen reader; the row beside it reads the episode's number, whether it is
 * Pro, heard or playing.
 */
@Composable
fun EpisodeTile(
    episodeNumber: Int,
    progressPercent: Int,
    isFinished: Boolean,
    isLocked: Boolean,
    imageUrl: String?,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .episodeArtBackground()
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        // Why: the thumbnail already shows the episode's number, so the badge stands in only without it.
        EpisodeArtImage(
            imageUrl = imageUrl,
            fallback = { EpisodeNumberBadge(episodeNumber) },
        )
        // Why: both badges share a corner, so a locked episode shows its lock even if it was heard before.
        if (isLocked) {
            LockOverlay()
        } else if (isFinished) {
            FinishedBadge()
        }
        if (!isFinished && progressPercent > 0) {
            EpisodeProgressBar(progressPercent)
        }
    }
}

@Composable
private fun EpisodeNumberBadge(episodeNumber: Int) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.size(sealSize),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = episodeNumber.toString(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun BoxScope.LockOverlay() {
    Box(
        modifier = Modifier
            .matchParentSize()
            .background(Color.Black.copy(alpha = LOCK_SCRIM_ALPHA)),
    )
    Icon(
        imageVector = Icons.Default.Lock,
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(badgePadding)
            .size(badgeSize),
    )
}

@Composable
private fun BoxScope.FinishedBadge() {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(badgePadding)
            .size(badgeSize),
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun BoxScope.EpisodeProgressBar(progressPercent: Int) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .align(Alignment.BottomStart)
            .fillMaxWidth()
            .height(progressHeight)
            .background(colorScheme.onPrimaryContainer.copy(alpha = PROGRESS_TRACK_ALPHA)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progressPercent.coerceIn(0, FULL_PERCENT.toInt()) / FULL_PERCENT)
                .height(progressHeight)
                .background(colorScheme.primary),
        )
    }
}
