package com.quare.bibleplanner.core.utils.mail

fun interface EncodeMailtoComponent {
    operator fun invoke(value: String): String
}
