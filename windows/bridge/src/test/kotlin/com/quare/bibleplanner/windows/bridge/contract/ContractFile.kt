package com.quare.bibleplanner.windows.bridge.contract

import java.io.File

// Why: the C# tests read the same files, so the two sides of the bridge can't disagree about a name.
internal fun readContractLines(name: String): List<String> =
    File(System.getProperty("bridge.contract"), name).readLines()
