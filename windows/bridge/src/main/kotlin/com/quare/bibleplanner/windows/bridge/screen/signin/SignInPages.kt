package com.quare.bibleplanner.windows.bridge.screen.signin

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.auth.UrlLauncher
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/*
 * Why: this process is headless, where Java can't open a browser, so the app opens the provider's page. A channel keeps
 * the page for a watch that starts late and gives it to one only.
 */
@OptIn(SupabaseExperimental::class)
internal class SignInPages : UrlLauncher {
    private val channel = Channel<LoginAction.OpenPage>(Channel.BUFFERED)
    val pages: Flow<LoginAction.OpenPage> = channel.receiveAsFlow()

    override suspend fun openUrl(
        supabase: SupabaseClient,
        url: String,
    ) {
        channel.send(LoginAction.OpenPage(url))
    }
}
