package com.quare.bibleplanner.watch.phone

import com.quare.bibleplanner.core.watch.domain.model.PhoneDestination
import com.quare.bibleplanner.core.watch.domain.usecase.OpenOnPhone
import com.quare.bibleplanner.core.watchlink.domain.model.PairedAppleWatchMessage
import com.quare.bibleplanner.core.watchlink.domain.model.WatchPhoneChannel
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/*
 * Why: watchOS brings nothing to the front of the iPhone. The app there goes to the screen in the background, and the
 * watch asks the person to open it.
 */
internal class OpenOnIphone(
    private val pairedIphone: PairedIphone,
) : OpenOnPhone {
    private val openTimeout: Duration = 10.seconds

    override suspend fun invoke(destination: PhoneDestination): Boolean {
        val url = destination.toUrlOrNull() ?: return false
        return withTimeoutOrNull(openTimeout) {
            pairedIphone.fetchAnswer(mapOf(PairedAppleWatchMessage.URL_KEY to url)) is PairedIphoneAnswer.Received
        } ?: false
    }

    // Why: without the app there, nothing on the iPhone reads the message that would open its store page.
    private fun PhoneDestination.toUrlOrNull(): String? = when (this) {
        PhoneDestination.LOGIN -> WatchPhoneChannel.LOGIN_URL
        PhoneDestination.PLANS -> WatchPhoneChannel.PLANS_URL
        PhoneDestination.PRO -> WatchPhoneChannel.PRO_URL
        PhoneDestination.STORE -> null
    }
}
