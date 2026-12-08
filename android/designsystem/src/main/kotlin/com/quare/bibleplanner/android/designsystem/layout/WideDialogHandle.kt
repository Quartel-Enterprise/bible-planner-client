package com.quare.bibleplanner.android.designsystem.layout

/*
 * Why: the dialog window gets the outside tap and the system back, not the screen in it. The screen leaves its own
 * close here, so those gestures reach its ViewModel, which tracks them as it tracks the X.
 */
class WideDialogHandle {
    var onDismissRequest: (() -> Unit)? = null
}
