package com.quare.bibleplanner.feature.connectwatch.presentation.model

/*
 * Why: the watch shows the code as "K7M 2QD", and it may be typed in lowercase or pasted with the space. Shared with
 * the screens, whose field draws what is typed before the ViewModel answers. Filtered before the uppercase, which turns
 * a letter like "ß" into two of the alphabet's.
 */
fun String.toWatchCode(): String =
    filter { character -> character in 'A'..'Z' || character in 'a'..'z' || character in '0'..'9' }
        .take(ConnectWatchUiState.CODE_LENGTH)
        .uppercase()

/*
 * Why: the caret stays after the code, so one pasted over a full code arrives after it, and cutting the text at six
 * characters would keep the old code. The Windows app's field has this rule too (WatchCode.cs), with the same tests.
 */
fun String.toWatchCode(previousCode: String): String {
    val added = removePrefix(previousCode).toWatchCode()
    return if (added.length == ConnectWatchUiState.CODE_LENGTH) added else toWatchCode()
}
