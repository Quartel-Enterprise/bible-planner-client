package com.quare.bibleplanner.android.navigation

import androidx.compose.runtime.Composable
import java.util.ServiceLoader

/*
 * Why: the pane beside a wide reader belongs to the chapter study's screen, which can't depend on the listening
 * player's module. The player's module lists its pane in META-INF/services, like a NativeEntryFactory.
 */
fun interface ReaderListenPane {
    @Composable
    fun Content(onListenClick: () -> Unit)
}

/*
 * Why: R8 only replaces ServiceLoader with direct constructor calls (no APK read on the main thread) when load()
 * takes the interface's own class loader and its result goes straight to iterator().
 */
fun loadReaderListenPane(): ReaderListenPane? = ServiceLoader
    .load(ReaderListenPane::class.java, ReaderListenPane::class.java.classLoader)
    .iterator()
    .asSequence()
    .firstOrNull()
