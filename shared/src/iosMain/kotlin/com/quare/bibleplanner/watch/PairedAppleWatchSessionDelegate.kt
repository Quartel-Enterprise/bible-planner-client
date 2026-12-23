package com.quare.bibleplanner.watch

import platform.Foundation.NSError
import platform.WatchConnectivity.WCSession
import platform.WatchConnectivity.WCSessionActivationState
import platform.WatchConnectivity.WCSessionDelegateProtocol
import platform.darwin.NSObject

internal class PairedAppleWatchSessionDelegate(
    private val onMessage: (message: Map<Any?, *>, reply: (Map<Any?, *>) -> Unit) -> Unit,
) : NSObject(),
    WCSessionDelegateProtocol {
    override fun session(
        session: WCSession,
        didReceiveMessage: Map<Any?, *>,
        replyHandler: (Map<Any?, *>?) -> Unit,
    ) {
        onMessage(didReceiveMessage, replyHandler)
    }

    override fun session(
        session: WCSession,
        activationDidCompleteWithState: WCSessionActivationState,
        error: NSError?,
    ) {
        // Why: the protocol requires it, and nothing here waits for the session.
    }

    override fun sessionDidBecomeInactive(session: WCSession) {
        // Why: the protocol requires it; the session starts again once it is deactivated.
    }

    // Why: the person switched to another of their watches, and the session has to start again for it.
    override fun sessionDidDeactivate(session: WCSession) {
        session.activateSession()
    }
}
