package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.watch.domain.model.OpenOnPhoneResult
import com.quare.bibleplanner.core.watch.domain.model.PhoneDestination

fun interface OpenOnPhone {
    suspend operator fun invoke(destination: PhoneDestination): OpenOnPhoneResult
}
