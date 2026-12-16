package com.quare.bibleplanner.core.episodes.data.datasource

import com.quare.bibleplanner.core.episodes.data.dto.EpisodeVoteDto
import com.quare.bibleplanner.core.episodes.data.model.EpisodeVoteKeyModel
import com.quare.bibleplanner.core.provider.supabase.testing.respondJson
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpMethod
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class EpisodeVoteRemoteDataSourceImplTest {
    private val key = EpisodeVoteKeyModel(
        userId = USER_ID,
        book = "genesis",
        episode = 2,
    )
    private val vote = EpisodeVoteDto(
        userId = USER_ID,
        book = "genesis",
        episode = 2,
        vote = "like",
        language = "pt-BR",
    )
    private lateinit var dataSource: EpisodeVoteRemoteDataSourceImpl
    private lateinit var requests: MutableList<RecordedRequest>

    @Test
    fun `GIVEN a row on the server WHEN fetching the vote THEN filters by user book and episode and returns it`() =
        runTest {
            // Given
            prepareScenario(responseBody = Json.encodeToString(listOf(vote)))

            // When
            val fetched = dataSource.fetchVoteOrNull(key)

            // Then
            assertEquals(vote, fetched)
            val request = requests.single()
            assertEquals(HttpMethod.Get, request.method)
            assertEquals("/rest/v1/episode_votes", request.path)
            assertEquals("eq.$USER_ID", request.query["user_id"])
            assertEquals("eq.genesis", request.query["book"])
            assertEquals("eq.2", request.query["episode"])
        }

    @Test
    fun `GIVEN no row on the server WHEN fetching the vote THEN returns null`() = runTest {
        // Given
        prepareScenario(responseBody = "[]")

        // When
        val fetched = dataSource.fetchVoteOrNull(key)

        // Then
        assertNull(fetched)
    }

    @Test
    fun `GIVEN a vote WHEN upserting THEN posts it resolving conflicts on user book and episode`() = runTest {
        // Given
        prepareScenario(responseBody = "[]")

        // When
        dataSource.upsert(vote)

        // Then
        val request = requests.single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("/rest/v1/episode_votes", request.path)
        assertEquals("user_id,book,episode", request.query["on_conflict"])
        assertEquals(
            Json.parseToJsonElement(
                """[{"user_id":"$USER_ID","book":"genesis","episode":2,"vote":"like","language":"pt-BR"}]""",
            ),
            Json.parseToJsonElement(request.body),
        )
    }

    @Test
    fun `GIVEN a vote key WHEN deleting THEN deletes the row of that user book and episode`() = runTest {
        // Given
        prepareScenario(responseBody = "[]")

        // When
        dataSource.delete(key)

        // Then
        val request = requests.single()
        assertEquals(HttpMethod.Delete, request.method)
        assertEquals("/rest/v1/episode_votes", request.path)
        assertEquals("eq.$USER_ID", request.query["user_id"])
        assertEquals("eq.genesis", request.query["book"])
        assertEquals("eq.2", request.query["episode"])
    }

    private class RecordedRequest(
        val method: HttpMethod,
        val path: String,
        val query: Map<String, String>,
        val body: String,
    )

    private fun prepareScenario(responseBody: String) {
        requests = mutableListOf()
        val recorded = requests
        val client = createSupabaseClient(
            supabaseUrl = "https://project.supabase.co",
            supabaseKey = "anon-key",
        ) {
            httpEngine = MockEngine(
                MockEngineConfig().apply {
                    dispatcher = Dispatchers.Unconfined
                    addHandler { request ->
                        recorded += RecordedRequest(
                            method = request.method,
                            path = request.url.encodedPath,
                            query = request.url.parameters
                                .entries()
                                .associate { (name, values) -> name to values.joinToString(",") },
                            body = request.body.toByteArray().decodeToString(),
                        )
                        respondJson(responseBody)
                    }
                },
            )
            install(Postgrest)
        }
        dataSource = EpisodeVoteRemoteDataSourceImpl(client)
    }

    private companion object {
        const val USER_ID = "user-1"
    }
}
