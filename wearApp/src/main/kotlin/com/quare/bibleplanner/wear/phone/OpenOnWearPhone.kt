package com.quare.bibleplanner.wear.phone

import android.content.Context
import android.content.Intent
import androidx.concurrent.futures.await
import androidx.core.net.toUri
import androidx.wear.remote.interactions.RemoteActivityHelper
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.core.watch.domain.model.OpenOnPhoneResult
import com.quare.bibleplanner.core.watch.domain.model.PhoneDestination
import com.quare.bibleplanner.core.watch.domain.usecase.OpenOnPhone
import com.quare.bibleplanner.core.watchlink.domain.model.WatchPhoneChannel
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal class OpenOnWearPhone(
    private val context: Context,
) : OpenOnPhone {
    private val openTimeout: Duration = 10.seconds

    // Why: each helper starts an executor of its own, so one is kept instead of one per tap.
    private val remoteActivityHelper = RemoteActivityHelper(context)

    // Why: Wear OS reports every failure the same way, and it is nearly always a phone that isn't near.
    override suspend fun invoke(destination: PhoneDestination): OpenOnPhoneResult = suspendRunCatching {
        withTimeoutOrNull(openTimeout) {
            remoteActivityHelper.startRemoteActivity(createIntent(destination)).await()
            OpenOnPhoneResult.OPENED
        }
    }.getOrNull() ?: OpenOnPhoneResult.PHONE_OUT_OF_REACH

    private fun createIntent(destination: PhoneDestination): Intent = Intent(Intent.ACTION_VIEW)
        .addCategory(Intent.CATEGORY_BROWSABLE)
        .setData(destination.toUrl().toUri())

    // Why: the phone's app has the watch's application id, so the watch's own package opens its store page.
    private fun PhoneDestination.toUrl(): String = when (this) {
        PhoneDestination.LOGIN -> WatchPhoneChannel.LOGIN_URL
        PhoneDestination.PLANS -> WatchPhoneChannel.PLANS_URL
        PhoneDestination.PRO -> WatchPhoneChannel.PRO_URL
        PhoneDestination.STORE -> "market://details?id=${context.packageName}"
    }
}
