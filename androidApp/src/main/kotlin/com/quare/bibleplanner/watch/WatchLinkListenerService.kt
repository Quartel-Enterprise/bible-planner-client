package com.quare.bibleplanner.watch

import com.google.android.gms.tasks.Task
import com.google.android.gms.wearable.WearableListenerService
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.core.watchlink.domain.model.WatchPhoneChannel
import com.quare.bibleplanner.core.watchlink.domain.usecase.AnswerPairedWatch
import kotlinx.coroutines.async
import kotlinx.coroutines.tasks.asTask
import org.koin.android.ext.android.inject

/*
 * Why: Google Play services only delivers a message between two apps with the same id and signing key, so the code
 * that arrives here comes from this app on a watch paired with this phone, and no confirmation is asked.
 */
class WatchLinkListenerService : WearableListenerService() {
    private val answerPairedWatch: AnswerPairedWatch by inject()
    private val applicationScope: ApplicationScope by inject()

    override fun onRequest(
        nodeId: String,
        path: String,
        request: ByteArray,
    ): Task<ByteArray>? = if (path == WatchPhoneChannel.APPROVE_PATH) {
        applicationScope.async { answerPairedWatch(request.decodeToString()).name.encodeToByteArray() }.asTask()
    } else {
        null
    }
}
