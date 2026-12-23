package com.quare.bibleplanner.core.books.domain.usecase

import kotlinx.coroutines.flow.Flow

/*
 * Why: a version picked on another device arrives with the account's data and becomes this device's a moment later.
 * This already answers with it in between, for whoever downloads as soon as the data arrives.
 */
fun interface ObserveAccountVersionId {
    operator fun invoke(): Flow<String>
}
