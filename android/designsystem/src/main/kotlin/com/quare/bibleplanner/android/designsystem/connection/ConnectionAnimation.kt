package com.quare.bibleplanner.android.designsystem.connection

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.quare.bibleplanner.android.designsystem.cover.rememberIsReducedMotion
import com.quare.bibleplanner.core.connection.data.ConnectionAnimations
import com.quare.bibleplanner.core.connection.domain.model.ConnectionIllustration

private const val PICTURE_RATIO = 320f / 220f
private const val DARK_LUMINANCE = 0.5f

// Why: the title under it says the same, so a screen reader skips the picture.
@Composable
fun ConnectionAnimation(
    illustration: ConnectionIllustration,
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < DARK_LUMINANCE
    val json = remember(illustration, isDark) {
        ConnectionAnimations.readJson(
            illustration = illustration,
            isDark = isDark,
        )
    }
    val composition by rememberLottieComposition(LottieCompositionSpec.JsonString(json))
    val isStill = rememberIsReducedMotion()
    val progress by animateLottieCompositionAsState(
        composition = composition,
        iterations = LottieConstants.IterateForever,
        isPlaying = !isStill,
    )
    LottieAnimation(
        composition = composition,
        progress = {
            if (isStill) {
                composition?.getProgressForFrame(
                    ConnectionAnimations.STILL_FRAME.toFloat(),
                ) ?: 0f
            } else {
                progress
            }
        },
        modifier = modifier
            .aspectRatio(PICTURE_RATIO)
            .clearAndSetSemantics {},
    )
}
