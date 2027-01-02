package com.quare.bibleplanner.core.connection.domain.usecase

// Why: the smallest request that reaches the database, for the person's own "try now". Its outcome is recorded as any other.
fun interface CheckConnection {
    suspend operator fun invoke(): Result<Unit>
}
