package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.data.mapper.BookSlugMapper
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.remoteconfig.domain.usecase.base.ObserveStringRemoteConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ObserveEpisodeBookIdsUseCaseTest {
    private lateinit var useCase: ObserveEpisodeBookIdsUseCase
    private lateinit var remoteConfig: FakeObserveStringRemoteConfig

    @Test
    fun `GIVEN the list in Remote Config WHEN observing THEN reads episodes_books defaulting to genesis`() = runTest {
        // Given
        prepareScenario(values = listOf("genesis"))

        // When
        val values = useCase().toList()

        // Then
        assertEquals(listOf(listOf(BookId.GEN)), values)
        assertEquals(listOf("episodes_books" to "genesis"), remoteConfig.requests)
    }

    @Test
    fun `GIVEN slugs out of order with spaces and capitals WHEN observing THEN returns the books in canonical order`() =
        runTest {
            // Given
            prepareScenario(values = listOf(" Exodus ,genesis, 1-samuel"))

            // When
            val values = useCase().toList()

            // Then
            assertEquals(
                listOf(
                    listOf(
                        BookId.GEN,
                        BookId.EXO,
                        BookId.FIRST_SA,
                    ),
                ),
                values,
            )
        }

    @Test
    fun `GIVEN unknown empty and repeated slugs WHEN observing THEN drops them`() = runTest {
        // Given
        prepareScenario(values = listOf("genesis,,narnia,genesis"))

        // When
        val values = useCase().toList()

        // Then
        assertEquals(listOf(listOf(BookId.GEN)), values)
    }

    @Test
    fun `GIVEN a value that maps to the same books WHEN observing THEN emits only the changes`() = runTest {
        // Given
        prepareScenario(
            values = listOf(
                "genesis",
                "genesis,narnia",
                "exodus",
            ),
        )

        // When
        val values = useCase().toList()

        // Then
        assertEquals(
            listOf(
                listOf(BookId.GEN),
                listOf(BookId.EXO),
            ),
            values,
        )
    }

    private fun prepareScenario(values: List<String>) {
        remoteConfig = FakeObserveStringRemoteConfig(values)
        useCase = ObserveEpisodeBookIdsUseCase(
            observeStringRemoteConfig = remoteConfig,
            bookSlugMapper = BookSlugMapper(),
        )
    }
}

private class FakeObserveStringRemoteConfig(
    private val values: List<String>,
) : ObserveStringRemoteConfig {
    val requests = mutableListOf<Pair<String, String>>()

    override fun invoke(
        key: String,
        default: String,
    ): Flow<String> {
        requests += key to default
        return flowOf(*values.toTypedArray())
    }
}
