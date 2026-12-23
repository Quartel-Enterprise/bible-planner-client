package com.quare.bibleplanner.watch.phone

internal sealed interface PairedIphoneAnswer {
    data class Received(
        val message: Map<Any?, *>,
    ) : PairedIphoneAnswer

    data object OutOfReach : PairedIphoneAnswer

    data object AppMissing : PairedIphoneAnswer

    data object Failed : PairedIphoneAnswer
}
