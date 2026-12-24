package com.quare.bibleplanner.watch.phone

import com.quare.bibleplanner.core.watch.domain.model.OpenOnPhoneResult
import com.quare.bibleplanner.core.watch.domain.model.PhoneDestination
import com.quare.bibleplanner.core.watch.domain.usecase.OpenOnPhone
import com.quare.bibleplanner.core.watchlink.domain.model.PairedAppleWatchMessage
import com.quare.bibleplanner.core.watchlink.domain.model.WatchPhoneChannel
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

    override suspend fun invoke(destination: PhoneDestination): OpenOnPhoneResult {
        val url = destination.toUrlOrNull() ?: return OpenOnPhoneResult.FAILED
        val answer = pairedIphone.fetchAnswer(
            message = mapOf(PairedAppleWatchMessage.URL_KEY to url),
            replyTimeout = openTimeout,
        )
        return when (answer) {
            is PairedIphoneAnswer.Received -> OpenOnPhoneResult.OPENED

            PairedIphoneAnswer.OutOfReach -> OpenOnPhoneResult.PHONE_OUT_OF_REACH

            PairedIphoneAnswer.AppMissing -> OpenOnPhoneResult.APP_MISSING

            // Why: an iPhone that left while the watch waited for its answer sends no error.
            PairedIphoneAnswer.Failed -> if (pairedIphone.isReachable) {
                OpenOnPhoneResult.FAILED
            } else {
                OpenOnPhoneResult.PHONE_OUT_OF_REACH
            }
        }
    }

    /*
     * Why: the sign-in would wait behind a closed app, so the watch asks the person to sign in there instead. Without the
     * app, nothing on the iPhone reads the message that would open its store page.
     */
    private fun PhoneDestination.toUrlOrNull(): String? = when (this) {
        PhoneDestination.PLANS -> WatchPhoneChannel.PLANS_URL
        PhoneDestination.PRO -> WatchPhoneChannel.PRO_URL
        PhoneDestination.LOGIN, PhoneDestination.STORE -> null
    }
}
