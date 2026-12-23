package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.watch.domain.model.PhoneDestination

// Why: false when the phone didn't get it, out of reach above all.
fun interface OpenOnPhone {
    suspend operator fun invoke(destination: PhoneDestination): Boolean
}
