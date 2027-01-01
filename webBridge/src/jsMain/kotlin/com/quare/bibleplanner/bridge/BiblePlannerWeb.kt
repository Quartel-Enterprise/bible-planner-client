@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.devsignin.domain.provider.DevSignInSecretProvider
import com.quare.bibleplanner.core.devsignin.domain.usecase.SignInToTestAccountAtLaunch
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.provider.analytics.domain.service.AnalyticsService
import com.quare.bibleplanner.core.provider.appcheck.domain.service.AppCheckTokenProvider
import com.quare.bibleplanner.core.provider.crashlytics.CallbackCrashReporter
import com.quare.bibleplanner.core.provider.crashlytics.domain.service.CrashReporter
import com.quare.bibleplanner.di.initializeKoinForWeb
import com.quare.bibleplanner.domain.usecase.InitializeAppContent
import kotlinx.browser.document
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.await
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.mp.KoinPlatform
import kotlin.js.Promise

// Why: the app's content lives as long as the page, like the Compose root's AppViewModel.
private var appScope: CoroutineScope? = null

/*
 * Why: the React app calls this once before it creates any presenter, the JS analogue of the iOS App init that
 * starts Koin. It also initializes the app's content, as the Compose root's AppViewModel does on the other platforms:
 * without it the books table stays empty and the Books tab finds nothing. A second call is ignored. The page brings
 * the App Check token from its Firebase SDK, as the Apple apps bring their Swift provider, where it reports its
 * errors, what records one in Crashlytics, and the test accounts' secret, which only the dev server has: null
 * everywhere else, and then no test account is offered. The page's Analytics takes the events and the user properties,
 * and drops what it may not send.
 */
fun startBiblePlanner(
    getAppCheckToken: () -> Promise<String?>,
    recordError: ((Throwable) -> Unit)?,
    devSignInSecret: String?,
    logAnalyticsEvent: (String, dynamic) -> Unit,
    setAnalyticsUserProperty: (String, String?) -> Unit,
    getAnalyticsAppInstanceId: () -> Promise<String?>,
) {
    if (appScope != null) return
    initializeKoinForWeb(
        overrideModules = listOfNotNull(
            createAppCheckModule(getAppCheckToken),
            createAnalyticsModule(
                BrowserAnalyticsService(
                    logPageEvent = logAnalyticsEvent,
                    setPageUserProperty = setAnalyticsUserProperty,
                    getPageAppInstanceId = getAnalyticsAppInstanceId,
                ),
            ),
            recordError?.let(::createCrashReporterModule),
            devSignInSecret?.let(::createDevSignInModule),
        ),
    )
    val koin = KoinPlatform.getKoin()
    val initializeAppContent = koin.get<InitializeAppContent>()
    val scope = MainScope()
    appScope = scope
    followPageVisibility(koin.get())
    initializeAppContent(scope)
}

/*
 * Why: the dev server opens the app signed in to the test account its address names (?test_account=pro), with no
 * click. Any other page ignores it, as it has no secret, and so does one with an account already signed in.
 */
fun signInToTestAccountAtLaunch(accountName: String) {
    KoinPlatform.getKoin().get<SignInToTestAccountAtLaunch>()(accountName)
}

private fun createAppCheckModule(getAppCheckToken: () -> Promise<String?>): Module = module {
    // Why: a rejected Promise awaits as a JS Error, not a Kotlin Exception, which suspendRunCatching wouldn't catch.
    single { AppCheckTokenProvider { getAppCheckToken().catch { null }.await() } }
}

private fun createAnalyticsModule(analyticsService: AnalyticsService): Module = module {
    single<AnalyticsService> { analyticsService }
}

private fun createCrashReporterModule(recordError: (Throwable) -> Unit): Module = module {
    single<CrashReporter> { CallbackCrashReporter(recordError) }
}

private fun createDevSignInModule(secret: String): Module = module {
    factory { DevSignInSecretProvider { secret } }
}

/*
 * Why: sync subscribes to Realtime only while the app is in the foreground, and pulls the account's data when
 * Realtime connects, so without this the web never pulls what other devices synced. The page's visibility is the
 * web's foreground, as the lifecycle is for AppViewModel on the other platforms.
 */
private fun followPageVisibility(appForegroundStateHolder: AppForegroundStateHolder) {
    val update = {
        if (document.asDynamic().hidden == true) {
            appForegroundStateHolder.onBackgrounded()
        } else {
            appForegroundStateHolder.onForegrounded()
        }
    }
    update()
    document.addEventListener("visibilitychange", { update() })
}
