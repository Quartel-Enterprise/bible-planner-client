package com.quare.bibleplanner.windows.bridge.session

// Why: an event on its way to a screen that just closed, or never opened, is no bug, so it is no crash report either.
internal class ScreenNotOpenException(
    id: Int,
) : IllegalArgumentException("The screen $id is not open")
