package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.books.domain.model.SelectedBibleTextSourceModel
import kotlinx.coroutines.flow.Flow

fun interface ObserveSelectedBibleTextSource {
    operator fun invoke(): Flow<SelectedBibleTextSourceModel>
}
