package com.quare.bibleplanner.core.episodes.data.sync

import com.quare.bibleplanner.core.episodes.data.dto.EpisodeProgressDto
import com.quare.bibleplanner.core.provider.supabase.testing.FakeRealtime
import com.quare.bibleplanner.core.provider.supabase.testing.respondJson
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.serializer.KotlinXSerializer
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpMethod
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

internal class EpisodeProgressRemoteStoreTest {
    private val commitTimestamp = Instant.parse("2026-12-07T10:00:00Z")
    private val serializer = KotlinXSerializer(Json)
    private val progress = EpisodeProgressDto(
        userId = USER_ID,
        book = "genesis",
        episode = 1,
        language = "pt-BR",
        positionSeconds = 120.5,
        isFinished = false,
        updatedAt = "2026-12-07T10:00:00Z",
        finishedAt = null,
        unfinishedAt = null,
    )
    private lateinit var remoteStore: EpisodeProgressRemoteStore
    private lateinit var requests: MutableList<RecordedRequest>
    private lateinit var realtime: FakeRealtime

    @Test
    fun `GIVEN pending progress WHEN upserting THEN posts it keyed by user book episode and language`() = runTest {
        // Given
        prepareScenario()

        // When
        remoteStore.upsert(listOf(progress))

        // Then
        val request = requests.single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("/rest/v1/episode_progress", request.path)
        assertEquals("user_id,book,episode,language", request.query["on_conflict"])
        assertEquals(
            Json.parseToJsonElement(
                """[{"user_id":"$USER_ID","book":"genesis","episode":1,"language":"pt-BR",""" +
                    """"position_seconds":120.5,"finished":false,"updated_at":"2026-12-07T10:00:00Z",""" +
                    """"finished_at":null,"unfinished_at":null}]""",
            ),
            Json.parseToJsonElement(request.body),
        )
    }

    @Test
    fun `GIVEN remote progress WHEN fetching THEN returns the rows of the user`() = runTest {
        // Given
        prepareScenario(responseBody = Json.encodeToString(listOf(progress)))

        // When
        val fetched = remoteStore.fetch(USER_ID)

        // Then
        assertEquals(listOf(progress), fetched)
        val request = requests.single()
        assertEquals("/rest/v1/episode_progress", request.path)
        assertEquals("eq.$USER_ID", request.query["user_id"])
    }

    @Test
    fun `GIVEN inserted and deleted rows WHEN observing remote THEN emits the inserted progress only`() = runTest {
        // Given
        val record = Json.encodeToJsonElement(progress).jsonObject
        prepareScenario(
            actions = listOf(
                PostgresAction.Insert(
                    record = record,
                    columns = emptyList(),
                    commitTimestamp = commitTimestamp,
                    serializer = serializer,
                ),
                PostgresAction.Delete(
                    oldRecord = record,
                    columns = emptyList(),
                    commitTimestamp = commitTimestamp,
                    serializer = serializer,
                ),
            ),
        )

        // When
        val emitted = remoteStore.observeRemote(USER_ID).toList()

        // Then
        assertEquals(listOf(progress), emitted)
        assertEquals(listOf("episode_progress_$USER_ID"), realtime.createdChannelIds)
    }

    private class RecordedRequest(
        val method: HttpMethod,
        val path: String,
        val query: Map<String, String>,
        val body: String,
    )

    private fun prepareScenario(
        responseBody: String = "[]",
        actions: List<PostgresAction> = emptyList(),
    ) {
        requests = mutableListOf()
        val recorded = requests
        realtime = FakeRealtime(actions = flowOf(*actions.toTypedArray()))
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
        remoteStore = EpisodeProgressRemoteStore(
            supabaseClient = client,
            realtime = realtime,
        )
    }

    private companion object {
        const val USER_ID = "user-1"
    }
}
