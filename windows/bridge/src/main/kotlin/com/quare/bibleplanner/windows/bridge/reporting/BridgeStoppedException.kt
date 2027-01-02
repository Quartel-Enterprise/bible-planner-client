package com.quare.bibleplanner.windows.bridge.reporting

// Why: what ends the process is always reported, even a failure of the network, which is otherwise left out.
internal class BridgeStoppedException(
    cause: Throwable,
) : Exception("The bridge stopped", cause)
