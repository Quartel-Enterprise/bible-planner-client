package com.quare.bibleplanner.android.designsystem.cover

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.MotionDurationScale

/*
 * Why: the system's "Remove animations" sets the animators' scale to 0. Compose keeps that scale in the context of its
 * effects as a snapshot state, so a change of the setting recomposes who read it.
 */
@Composable
fun rememberIsReducedMotion(): Boolean =
    rememberCoroutineScope().coroutineContext[MotionDurationScale]?.scaleFactor == 0f
