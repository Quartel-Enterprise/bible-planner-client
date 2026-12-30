package com.quare.bibleplanner.core.devsignin.domain.model

enum class TestAccount {
    FREE,
    PRO,
    ;

    companion object {
        fun fromNameOrNull(name: String?): TestAccount? = entries.firstOrNull { account ->
            account.name.equals(name, ignoreCase = true)
        }
    }
}
