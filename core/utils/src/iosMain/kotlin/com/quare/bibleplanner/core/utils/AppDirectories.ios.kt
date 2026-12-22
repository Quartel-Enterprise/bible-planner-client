package com.quare.bibleplanner.core.utils

import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask

// Why: Application Support, not Caches, so iOS never purges what the person keeps for offline.
fun resolveAppDataDirectory(): String = NSSearchPathForDirectoriesInDomains(
    directory = NSApplicationSupportDirectory,
    domainMask = NSUserDomainMask,
    expandTilde = true,
).first() as String
