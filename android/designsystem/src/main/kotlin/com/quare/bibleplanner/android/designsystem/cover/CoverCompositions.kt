package com.quare.bibleplanner.android.designsystem.cover

import androidx.compose.runtime.Immutable
import com.airbnb.lottie.LottieComposition

// Why: the parsed files of one cover. A series' cover has no grey one, as it is always in full color.
@Immutable
class CoverCompositions internal constructor(
    internal val colored: LottieComposition,
    internal val grey: LottieComposition?,
)
