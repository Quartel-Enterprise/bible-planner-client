package com.quare.bibleplanner.windows.bridge.devsignin

import co.touchlab.kermit.Logger
import java.io.File
import java.util.Properties

private const val SECRET_KEY = "secret"

/*
 * Why: the test accounts' secret of a development build. The file is Gradle's, in the build folder, and never ships:
 * null without it or without its value, as in an installed app, which then offers no test account. A file that can't
 * be read is as good as none.
 */
internal fun readDevSignInSecretOrNull(path: String?): String? {
    val file = path?.let(::File)?.takeIf(File::isFile) ?: return null
    return runCatching { Properties().apply { file.reader().use(::load) } }
        .onFailure { failure ->
            Logger.withTag("DevSignIn").w(failure) { "The test accounts' file can't be read" }
        }.getOrNull()
        ?.getProperty(SECRET_KEY)
        ?.trim()
        ?.takeIf(String::isNotEmpty)
}
