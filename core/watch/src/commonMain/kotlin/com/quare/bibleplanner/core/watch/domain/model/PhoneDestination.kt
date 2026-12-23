package com.quare.bibleplanner.core.watch.domain.model

enum class PhoneDestination(
    val analyticsValue: String,
) {
    LOGIN(analyticsValue = "login"),
    PLANS(analyticsValue = "plans"),
    STORE(analyticsValue = "store"),
}
