package com.quare.bibleplanner.core.utils.url

fun interface EncodeUriComponent {
    operator fun invoke(value: String): String
}
