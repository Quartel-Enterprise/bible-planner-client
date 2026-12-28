package com.quare.bibleplanner.windows.bridge.reporting

// Why: a file's error names its path, and Windows names the folder of each person after them.
internal class HideHomeFolder(
    homeFolder: String,
) {
    // Why: also as a JSON text escapes it, which a decoding error quotes.
    private val folders = listOf(
        homeFolder,
        homeFolder.replace('\\', '/'),
        homeFolder.replace(
            oldValue = "\\",
            newValue = "\\\\",
        ),
    ).filter(String::isNotBlank).distinct()

    operator fun invoke(text: String): String = folders.fold(text) { hidden, folder ->
        hidden.replace(
            oldValue = folder,
            newValue = "~",
            ignoreCase = true,
        )
    }
}
