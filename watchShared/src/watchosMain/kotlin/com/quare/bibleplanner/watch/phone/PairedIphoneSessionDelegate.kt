package com.quare.bibleplanner.watch.phone

import kotlinx.cinterop.UnsafeNumber
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import platform.Foundation.NSError
import platform.WatchConnectivity.WCSession
import platform.WatchConnectivity.WCSessionActivationState
import platform.WatchConnectivity.WCSessionActivationStateActivated
import platform.WatchConnectivity.WCSessionDelegateProtocol
import platform.darwin.NSObject

internal class PairedIphoneSessionDelegate :
    NSObject(),
    WCSessionDelegateProtocol {
    val isActivated: StateFlow<Boolean>
        field = MutableStateFlow(false)
    val isReachable: StateFlow<Boolean>
        field = MutableStateFlow(false)

    @OptIn(UnsafeNumber::class)
    override fun session(
        session: WCSession,
        activationDidCompleteWithState: WCSessionActivationState,
        error: NSError?,
    ) {
        isReachable.value = session.reachable
        isActivated.value = activationDidCompleteWithState == WCSessionActivationStateActivated
    }

    override fun sessionReachabilityDidChange(session: WCSession) {
        isReachable.value = session.reachable
    }
}
