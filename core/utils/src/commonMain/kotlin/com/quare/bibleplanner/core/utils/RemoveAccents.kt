package com.quare.bibleplanner.core.utils

private const val ACCENTED_CHARS = "ÁÉÍÓÚáéíóúÂÊÔâêôÃÕãõÀàÇçÑñÜü"
private const val PLAIN_CHARS = "AEIOUaeiouAEOaeoAOaoAaCcNnUu"

// Why: the searches match a book or a note whatever accents the user typed.
fun String.removeAccents(): String = map { char ->
    val index = ACCENTED_CHARS.indexOf(char)
    if (index != -1) PLAIN_CHARS[index] else char
}.joinToString(separator = "")
