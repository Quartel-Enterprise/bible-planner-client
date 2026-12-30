package com.quare.bibleplanner.core.inappupdate

import android.app.ActivityManager
import android.content.Context
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import com.quare.bibleplanner.core.inappupdate.domain.usecase.ObserveHasLeftApp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/*
 * Why: the main activity also stops under a rewarded ad, or under another app's screen it opened in its own task (a
 * photo picker, a sign-in page), and the person comes back from those expecting the app as they left it. So this goes
 * by the whole process, and by what is on top of the app's task.
 */
internal class AndroidObserveHasLeftApp(
    private val context: Context,
) : ObserveHasLeftApp {
    override fun invoke(): Flow<Boolean> = ProcessLifecycleOwner
        .get()
        .lifecycle
        .currentStateFlow
        .map { state -> !state.isAtLeast(Lifecycle.State.STARTED) && !hasOtherAppOnTop() }

    private fun hasOtherAppOnTop(): Boolean = context
        .getSystemService(ActivityManager::class.java)
        .appTasks
        // Why: the system throws, whatever its doc says, for a task the person swiped away since it was listed.
        .mapNotNull { task -> runCatching { task.taskInfo?.topActivity }.getOrNull() }
        .any { activity -> activity.packageName != context.packageName }
}
