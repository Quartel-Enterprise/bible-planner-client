package com.quare.bibleplanner.feature.login.presentation

import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.login.domain.model.LoginProvider
import com.quare.bibleplanner.feature.login.presentation.factory.DesktopAuthSuccessHtmlFactory
import com.quare.bibleplanner.feature.login.presentation.mapper.LanguageToDesktopAuthSuccessStringsMapper
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.FlowType
import io.github.jan.supabase.auth.MemoryCodeVerifierCache
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.UrlLauncher
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.createSupabaseClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.http.headersOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import java.net.ConnectException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

// Why: runBlocking, since the page comes over a real socket, and a test clock would run out of the wait for it at once.
@OptIn(SupabaseExperimental::class)
internal class JvmSignInStarterTest {
    private val browser = HttpClient.newHttpClient()
    private val tokenRequests = mutableListOf<String>()
    private lateinit var openedPage: CompletableDeferred<Url>
    private lateinit var supabaseClient: SupabaseClient
    private lateinit var starter: JvmSignInStarter

    @BeforeTest
    fun setUp() {
        openedPage = CompletableDeferred()
        supabaseClient = createClient()
        starter = JvmSignInStarter(
            supabaseClient = supabaseClient,
            getDesktopAuthPageHtmlResult = GetDesktopAuthPageHtmlResult(
                getThemeOptionFlow = { MutableStateFlow(Theme.SYSTEM) },
                getAppLanguageFlow = { MutableStateFlow(Language.ENGLISH) },
                desktopAuthSuccessHtmlFactory = DesktopAuthSuccessHtmlFactory(
                    getResourcesAsTextResult = GetResourcesAsTextResult(),
                    languageToDesktopAuthSuccessStringsMapper = LanguageToDesktopAuthSuccessStringsMapper(),
                ),
            ),
        )
    }

    @Test
    fun `GIVEN the browser comes back with a code WHEN signing in THEN exchanges it for the session`() = runSignIn {
        // When
        val page = visit("$redirectUrl/?code=the-code")

        // Then
        assertEquals(Result.success(SignInStart.STARTED), signIn.await())
        assertEquals("the-access-token", supabaseClient.auth.currentAccessTokenOrNull())
        assertContains(tokenRequests.single(), "the-code")
        assertContains(page.body(), "Signed in!")
    }

    @Test
    fun `GIVEN the page of the provider WHEN opening it THEN asks for a code only this app can use`() = runSignIn {
        // When
        val parameters = openedPage.await().parameters

        // Then
        assertEquals("google", parameters["provider"])
        assertTrue(parameters["code_challenge"].orEmpty().isNotBlank())
        signIn.cancelAndJoin()
    }

    @Test
    fun `GIVEN the person refuses on the page of the provider WHEN signing in THEN is canceled and not failed`() =
        runSignIn {
            // When
            val page = visit("$redirectUrl/?error=access_denied&error_description=The+user+denied")

            // Then
            assertEquals(Result.success(SignInStart.CANCELED), signIn.await())
            assertContains(page.body(), "Not signed in")
            assertNull(supabaseClient.auth.currentAccessTokenOrNull())
        }

    @Test
    fun `GIVEN the server refuses the account WHEN signing in THEN fails with what it said`() = runSignIn {
        // When
        visit("$redirectUrl/?error=server_error&error_description=Error+getting+user+email+from+external+provider")

        // Then
        assertEquals("Error getting user email from external provider", signIn.await().exceptionOrNull()?.message)
    }

    @Test
    fun `GIVEN the server bans the account WHEN signing in THEN fails and is not taken for a cancel`() = runSignIn {
        // When
        visit("$redirectUrl/?error=access_denied&error_code=user_banned&error_description=User+is+banned")

        // Then
        assertEquals("User is banned", signIn.await().exceptionOrNull()?.message)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `GIVEN nobody finishes in the browser WHEN ten minutes pass THEN fails instead of waiting for good`() =
        runTest {
            // Given
            val signIn = async { starter(LoginProvider.GOOGLE) }

            // When
            val result = signIn.await()

            // Then
            assertIs<SignInTimeoutException>(result.exceptionOrNull())
            assertEquals(10.minutes.inWholeMilliseconds, currentTime)
        }

    @Test
    fun `GIVEN requests that are no answer WHEN signing in THEN keeps waiting for the page`() = runSignIn {
        // When
        val statuses = listOf("/favicon.ico", "/", "/?access_token=somebody-else", "/other?code=x")
            .map { path -> visit("$redirectUrl$path").statusCode() }

        // Then
        assertEquals(List(4) { 404 }, statuses)
        assertTrue(signIn.isActive)
        signIn.cancelAndJoin()
    }

    @Test
    fun `GIVEN the login closed WHEN the browser comes back THEN nothing listens anymore`() = runSignIn {
        // Given
        val url = redirectUrl

        // When
        signIn.cancelAndJoin()

        // Then
        assertFailsWith<ConnectException> { visit("$url/?code=late") }
    }

    private class Scenario(
        val signIn: Deferred<Result<SignInStart>>,
        val redirectUrl: String,
    )

    private fun runSignIn(block: suspend Scenario.() -> Unit) {
        runBlocking {
            val signIn = async { starter(LoginProvider.GOOGLE) }
            val redirectUrl = checkNotNull(openedPage.await().parameters["redirect_to"])
            Scenario(
                signIn = signIn,
                redirectUrl = redirectUrl,
            ).block()
        }
    }

    private suspend fun visit(url: String): HttpResponse<String> = CompletableDeferred<HttpResponse<String>>()
        .also { response ->
            browser
                .sendAsync(HttpRequest.newBuilder(URI(url)).build(), HttpResponse.BodyHandlers.ofString())
                .whenComplete { result, error ->
                    if (error == null) {
                        response.complete(result)
                    } else {
                        response.completeExceptionally(error.cause ?: error)
                    }
                }
        }.await()

    private fun createClient(): SupabaseClient = createSupabaseClient(
        supabaseUrl = "https://test.supabase.co",
        supabaseKey = "anon-key",
    ) {
        httpEngine = MockEngine { request ->
            tokenRequests += request.body.toByteArray().decodeToString()
            respond(
                content = SESSION,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        install(Auth) {
            flowType = FlowType.PKCE
            sessionManager = MemorySessionManager()
            codeVerifierCache = MemoryCodeVerifierCache()
            autoLoadFromStorage = false
            alwaysAutoRefresh = false
            enableLifecycleCallbacks = false
            urlLauncher = UrlLauncher { _, url -> openedPage.complete(Url(url)) }
        }
    }

    private companion object {
        const val SESSION = """{"access_token":"the-access-token","refresh_token":"refresh","expires_in":3600,""" +
            """"token_type":"bearer","user":{"id":"user","aud":"authenticated"}}"""
    }
}
