package com.quare.bibleplanner.feature.chat.data.datasource

import com.quare.bibleplanner.core.provider.supabase.testing.SseMockEngine
import com.quare.bibleplanner.feature.chat.data.dto.AskChatRequestDto
import com.quare.bibleplanner.feature.chat.data.dto.ChatDoneDto
import com.quare.bibleplanner.feature.chat.data.dto.ChatQuoteDto
import com.quare.bibleplanner.feature.chat.data.model.ChatStreamEvent
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.functions.functions
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

internal class ChatStreamRemoteDataSourceImplTest {
    private val content = "Deus avisou Caim: “o pecado jaz à porta” (Gênesis 4:7)."
    private val request = AskChatRequestDto(
        conversationId = null,
        message = "O que Deus disse a Caim?",
        language = "pt-BR",
        context = null,
    )
    private lateinit var dataSource: ChatStreamRemoteDataSourceImpl

    @Test
    fun `GIVEN a done event with quotes WHEN streaming THEN the answer carries where it quotes Scripture`() = runTest {
        // Given
        prepareScenario(
            sseEvent(
                event = "done",
                data = donePayload(quotes = """"quotes":[{"start":19,"end":39,"reference":"Gênesis 4:7"}],"""),
            ),
        )

        // When
        val events = dataSource.streamAnswer(request).toList()

        // Then
        assertEquals(
            expected = listOf(
                ChatStreamEvent.Done(
                    done(
                        quotes = listOf(
                            ChatQuoteDto(
                                start = 19,
                                end = 39,
                                reference = "Gênesis 4:7",
                            ),
                        ),
                    ),
                ),
            ),
            actual = events,
        )
    }

    @Test
    fun `GIVEN a done event with quotes WHEN streaming THEN the offsets cut the quoted words`() = runTest {
        // Given
        prepareScenario(
            sseEvent(
                event = "done",
                data = donePayload(quotes = """"quotes":[{"start":19,"end":39,"reference":"Gênesis 4:7"}],"""),
            ),
        )

        // When
        val payload = assertIs<ChatStreamEvent.Done>(dataSource.streamAnswer(request).toList().single()).payload

        // Then
        val quote = payload.quotes.orEmpty().single()
        assertEquals(
            expected = "o pecado jaz à porta",
            actual = payload.content.substring(quote.start ?: -1, quote.end ?: -1),
        )
    }

    @Test
    fun `GIVEN a done event without the quotes key WHEN streaming THEN the answer still arrives`() = runTest {
        // Given
        prepareScenario(
            sseEvent(
                event = "done",
                data = donePayload(quotes = ""),
            ),
        )

        // When
        val events = dataSource.streamAnswer(request).toList()

        // Then
        assertEquals(
            expected = listOf(ChatStreamEvent.Done(done(quotes = null))),
            actual = events,
        )
    }

    @Test
    fun `GIVEN a done event that quotes nothing WHEN streaming THEN the answer has an empty list of quotes`() =
        runTest {
            // Given
            prepareScenario(
                sseEvent(
                    event = "done",
                    data = donePayload(quotes = """"quotes":[],"""),
                ),
            )

            // When
            val events = dataSource.streamAnswer(request).toList()

            // Then
            assertEquals(
                expected = listOf(ChatStreamEvent.Done(done(quotes = emptyList()))),
                actual = events,
            )
        }

    @Test
    fun `GIVEN a quote without a reference WHEN streaming THEN it is read without one`() = runTest {
        // Given
        prepareScenario(
            sseEvent(
                event = "done",
                data = donePayload(quotes = """"quotes":[{"start":19,"end":39}],"""),
            ),
        )

        // When
        val events = dataSource.streamAnswer(request).toList()

        // Then
        assertEquals(
            expected = listOf(
                ChatStreamEvent.Done(
                    done(
                        quotes = listOf(
                            ChatQuoteDto(
                                start = 19,
                                end = 39,
                                reference = null,
                            ),
                        ),
                    ),
                ),
            ),
            actual = events,
        )
    }

    @Test
    fun `GIVEN quotes missing a start or an end WHEN streaming THEN the answer still arrives`() = runTest {
        // Given
        prepareScenario(
            sseEvent(
                event = "done",
                data = donePayload(
                    quotes = """"quotes":[{"end":39,"reference":"Gênesis 4:7"},{"start":19},""" +
                        """{"start":19,"end":39,"kind":"new"}],""",
                ),
            ),
        )

        // When
        val events = dataSource.streamAnswer(request).toList()

        // Then
        assertEquals(
            expected = listOf(
                ChatStreamEvent.Done(
                    done(
                        quotes = listOf(
                            ChatQuoteDto(
                                start = null,
                                end = 39,
                                reference = "Gênesis 4:7",
                            ),
                            ChatQuoteDto(
                                start = 19,
                                end = null,
                                reference = null,
                            ),
                            ChatQuoteDto(
                                start = 19,
                                end = 39,
                                reference = null,
                            ),
                        ),
                    ),
                ),
            ),
            actual = events,
        )
    }

    @Test
    fun `GIVEN deltas before the done event WHEN streaming THEN the done event brings the quotes`() = runTest {
        // Given
        prepareScenario(
            sseEvent(
                event = "delta",
                data = """{"text":"Deus avisou Caim"}""",
            ),
            sseEvent(
                event = "done",
                data = donePayload(quotes = """"quotes":[{"start":19,"end":39,"reference":"Gênesis 4:7"}],"""),
            ),
        )

        // When
        val events = dataSource.streamAnswer(request).toList()

        // Then
        assertEquals(
            expected = listOf(
                ChatStreamEvent.Delta("Deus avisou Caim"),
                ChatStreamEvent.Done(
                    done(
                        quotes = listOf(
                            ChatQuoteDto(
                                start = 19,
                                end = 39,
                                reference = "Gênesis 4:7",
                            ),
                        ),
                    ),
                ),
            ),
            actual = events,
        )
    }

    private fun done(quotes: List<ChatQuoteDto>?): ChatDoneDto = ChatDoneDto(
        conversationId = "c1",
        assistantMessageId = "m1",
        content = content,
        quotes = quotes,
        usedCount = 3,
        freeLimit = 10,
        isPro = false,
    )

    private fun donePayload(quotes: String): String =
        """{"conversation_id":"c1","assistant_message_id":"m1","content":"$content",$quotes"used_count":3,"free_limit":10,"is_pro":false}"""

    private fun sseEvent(
        event: String,
        data: String,
    ): String = "event: $event\ndata: $data\n\n"

    private fun prepareScenario(vararg events: String) {
        val client = createSupabaseClient(
            supabaseUrl = "https://project.supabase.co",
            supabaseKey = "anon-key",
        ) {
            httpEngine = SseMockEngine(
                MockEngine(
                    MockEngineConfig().apply {
                        dispatcher = Dispatchers.Unconfined
                        addHandler {
                            respond(
                                content = events.joinToString(separator = ""),
                                status = HttpStatusCode.OK,
                                headers = headersOf(
                                    name = HttpHeaders.ContentType,
                                    value = "text/event-stream",
                                ),
                            )
                        }
                    },
                ),
            )
            install(Functions)
        }
        dataSource = ChatStreamRemoteDataSourceImpl(
            functions = client.functions,
            json = Json { ignoreUnknownKeys = true },
        )
    }
}
