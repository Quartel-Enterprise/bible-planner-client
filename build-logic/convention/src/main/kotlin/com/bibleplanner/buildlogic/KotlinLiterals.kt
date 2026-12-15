package com.bibleplanner.buildlogic

private const val SPACE_CODE = 0x20

// Why: the generators write file contents and strings into Kotlin source, so every character must survive as is.
internal fun String.toKotlinLiteral(): String = buildString {
    append('"')
    this@toKotlinLiteral.forEach { char ->
        when (char) {
            '\\' -> append("\\\\")
            '"' -> append("\\\"")
            '$' -> append("\\$")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else -> if (char.code < SPACE_CODE) append("\\u%04x".format(char.code)) else append(char)
        }
    }
    append('"')
}
