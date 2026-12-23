package com.quare.bibleplanner.core.watch.domain.model

enum class PhoneDestination(
    val analyticsValue: String,
) {
    LOGIN(analyticsValue = "login"),
    PLANS(analyticsValue = "plans"),
    PRO(analyticsValue = "pro"),
    STORE(analyticsValue = "store"),
}
