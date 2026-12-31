package com.quare.bibleplanner.core.covers.fixture

import com.quare.bibleplanner.core.covers.data.datasource.CoverFilesSource
import com.quare.bibleplanner.core.covers.data.model.CoverFilesLocation
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.utils.io.ByteChannel
import io.ktor.utils.io.cancel
import io.ktor.utils.io.writeStringUtf8
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.io.IOException

private typealias CoversAnswer = suspend MockRequestHandleScope.() -> HttpResponseData

// Why: the published covers of three made-up books, whose files name the version, the kind and the book they are of.
internal class CoversServer(
    testDispatcher: CoroutineDispatcher,
) {
    val books: List<String> = listOf("judges", "ruth", "amos")
    val requests = mutableListOf<Url>()
    var locationRequests = 0
        private set
    var version = "v3"
    var grant: String? = "grant-1"
    var expiresAt: Long? = null
    var isOffline = false
    private val answers = mutableMapOf<String, CoversAnswer>()

    val source: CoverFilesSource = CoverFilesSource {
        locationRequests += 1
        if (isOffline) throw IOException("offline")
        CoverFilesLocation(
            version = version,
            baseUrl = "https://media.test/art/$version/",
            grant = grant,
            expiresAtEpochMillis = expiresAt,
        )
    }

    val httpClient = HttpClient(
        MockEngine(
            MockEngineConfig().apply {
                dispatcher = testDispatcher
                reuseHandlers = true
                addHandler { request ->
                    requests += request.url
                    if (isOffline) throw IOException("offline")
                    val path = request.url.encodedPath.removePrefix("/art/")
                    answers[path]?.invoke(this) ?: respondPublished(path)
                }
            },
        ),
    )

    // Why: the file as it is published, one line, which is what a cover's colored copy must be.
    fun coverOf(
        kind: CoverKind,
        book: String,
        version: String = "v3",
    ): String = lottieJson("$version $kind $book")

    fun greyOf(
        kind: CoverKind,
        book: String,
        version: String = "v3",
    ): String = greyLottieJson("$version $kind $book")

    fun packOf(
        kind: CoverKind,
        version: String = "v3",
    ): String = books.joinToString(separator = "\n") { book ->
        coverOf(
            kind = kind,
            book = book,
            version = version,
        )
    }

    fun answer(
        path: String,
        body: String,
    ) {
        answers[path] = { respond(body) }
    }

    fun answerWith(
        path: String,
        answer: CoversAnswer,
    ) {
        answers[path] = answer
    }

    // Why: the connection drops after a part of the file.
    fun cutStream(
        path: String,
        part: String,
    ) {
        answers[path] = {
            respond(
                ByteChannel(autoFlush = true).apply {
                    writeStringUtf8(part)
                    cancel(IOException("connection reset"))
                },
            )
        }
    }

    fun restore() {
        answers.clear()
        isOffline = false
    }

    fun countOf(path: String): Int = requests.count { it.encodedPath == "/art/$path" }

    private fun MockRequestHandleScope.respondPublished(path: String): HttpResponseData {
        val pathVersion = path.substringBefore('/')
        val file = path.substringAfter('/')
        val body = when {
            file == "index.json" -> INDEX

            file == "book-covers.txt" -> packOf(
                kind = CoverKind.BOOK,
                version = pathVersion,
            )

            file == "covers.txt" -> packOf(
                kind = CoverKind.SERIES,
                version = pathVersion,
            )

            file.startsWith("book-headers/") -> coverOf(
                kind = CoverKind.BOOK_HEADER,
                book = file.removePrefix("book-headers/").removeSuffix(".json"),
                version = pathVersion,
            )

            else -> null
        }
        return if (body == null) {
            respond(
                content = "",
                status = HttpStatusCode.NotFound,
            )
        } else {
            respond(body)
        }
    }

    private companion object {
        const val INDEX = """{"books":[
            {"book":"judges","scene":[{"chapter":6,"startVerse":36,"endVerse":38}],
                "finale":[{"chapter":6,"startVerse":39,"endVerse":40}]},
            {"book":"ruth","scene":[{"chapter":3,"startVerse":15,"endVerse":17}],
                "finale":[{"chapter":4,"startVerse":17,"endVerse":22}]},
            {"book":"amos","scene":[{"chapter":1,"startVerse":1,"endVerse":1}],"finale":[]}
        ]}"""
    }
}
