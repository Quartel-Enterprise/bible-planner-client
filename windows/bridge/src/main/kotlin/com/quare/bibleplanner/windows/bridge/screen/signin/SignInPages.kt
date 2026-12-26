package com.quare.bibleplanner.windows.bridge.screen.signin

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.auth.UrlLauncher
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/*
 * Why: this process is headless, where Java can't open a browser, so the app opens the provider's page. The app's one Supabase
 * client gets this once, and the login on screen watches it; a page that comes after its login closed is dropped.
 */
@OptIn(SupabaseExperimental::class)
internal class SignInPages : UrlLauncher {
    val pages: SharedFlow<LoginAction.OpenPage>
        field = MutableSharedFlow<LoginAction.OpenPage>()

    override suspend fun openUrl(
        supabase: SupabaseClient,
        url: String,
    ) {
        pages.emit(LoginAction.OpenPage(url))
    }
}
