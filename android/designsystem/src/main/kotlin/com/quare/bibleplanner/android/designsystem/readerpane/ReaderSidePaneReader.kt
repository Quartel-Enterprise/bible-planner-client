package com.quare.bibleplanner.android.designsystem.readerpane

// Why: the pane only knows the reader beside it through this, since the reader lives in another module.
interface ReaderSidePaneReader {
    fun onTabSelect(tab: ReaderSidePaneTab)

    fun onListenClick()
}
