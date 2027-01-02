package com.quare.bibleplanner

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.KeyboardShortcutGroup
import android.view.Menu
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.lifecycleScope
import com.quare.bibleplanner.core.devsignin.domain.usecase.SignInToTestAccountAtLaunch
import com.quare.bibleplanner.core.devsignin.launch.getLaunchTestAccountName
import com.quare.bibleplanner.core.model.route.BibleVersionSelectorRoute
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.platform.CurrentActivityProvider
import com.quare.bibleplanner.core.provider.platform.KeyboardShortcutsHelper
import com.quare.bibleplanner.core.provider.supabase.SupabaseDeeplinkHandler
import com.quare.bibleplanner.core.readingreminder.domain.usecase.OpenReminderDay
import com.quare.bibleplanner.core.todayreading.domain.usecase.OpenTodayWidget
import com.quare.bibleplanner.core.utils.orFalse
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeShareLinkOpener
import com.quare.bibleplanner.notification.AndroidBibleVersionDownloadNotifier
import com.quare.bibleplanner.notification.NotificationAnalyticsType
import com.quare.bibleplanner.notification.READING_REMINDER_NOTIFICATION_ID
import com.quare.bibleplanner.notification.getReminderDayOrNull
import com.quare.bibleplanner.watch.WatchConnectedNotice
import com.quare.bibleplanner.watch.WatchPhoneLinkOpener
import com.quare.bibleplanner.widget.getTodayWidgetStateOrNull
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : ComponentActivity() {
    private val viewModel: MainActivityViewModel by viewModel()
    private val supabaseDeeplinkHandler: SupabaseDeeplinkHandler by inject()
    private val trackEvent: TrackEvent by inject()
    private val currentActivityProvider: CurrentActivityProvider by inject()
    private val keyboardShortcutsHelper: KeyboardShortcutsHelper by inject()
    private val nativeAppRoot: NativeAppRoot by inject()
    private val episodeShareLinkOpener: EpisodeShareLinkOpener by inject()
    private val watchPhoneLinkOpener: WatchPhoneLinkOpener by inject()
    private val openReminderDay: OpenReminderDay by inject()
    private val openTodayWidget: OpenTodayWidget by inject()
    private val signInToTestAccountAtLaunch: SignInToTestAccountAtLaunch by inject()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase.withAppLanguage())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        currentActivityProvider.activity = this
        supabaseDeeplinkHandler.handle(intent)
        handleNotificationIntent(intent)
        // Why: an activity recreated (a theme change, process restored) keeps its intent, which was opened already.
        if (savedInstanceState == null) {
            handleLink(intent)
            handleReadingReminder(intent)
            handleTodayWidget(intent)
            handleWatchConnectedNotice(intent)
            handleTestAccount(intent)
        }

        setContent {
            val isDynamicColorsOn by viewModel.isDynamicColorsEnabled.collectAsState()
            val getSpecificColors: @Composable (Boolean) -> ColorScheme? = { isAppInDarkTheme ->
                getAndroidSpecificColorScheme(
                    isDynamicColorsOn = isDynamicColorsOn,
                    isAppInDarkTheme = isAppInDarkTheme,
                )
            }
            val onThemeResolved: (Boolean) -> Unit = { isAppInDarkTheme ->
                enableEdgeToEdge(statusBarStyle = getStatusBarStyle(isAppInDarkTheme))
            }
            Box(modifier = Modifier.exposeTestTagsToUiAutomator()) {
                nativeAppRoot.Content(
                    getSpecificColors = getSpecificColors,
                    onThemeResolved = onThemeResolved,
                )
            }
        }
    }

    // Why: the keys of the screen on top, for the list the system shows on Meta + /.
    override fun onProvideKeyboardShortcuts(
        data: MutableList<KeyboardShortcutGroup>,
        menu: Menu?,
        deviceId: Int,
    ) {
        super.onProvideKeyboardShortcuts(data, menu, deviceId)
        data += keyboardShortcutsHelper.groups
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        supabaseDeeplinkHandler.handle(intent)
        handleNotificationIntent(intent)
        handleLink(intent)
        handleReadingReminder(intent)
        handleTodayWidget(intent)
        handleWatchConnectedNotice(intent)
        handleTestAccount(intent)
    }

    /*
     * Why: an episode's share link (www.bibleplanner.app/e/...), an App Link, opens that episode at launch or running,
     * and so does what the watch opens here (bibleplanner://login, bibleplanner://plans, bibleplanner://pro).
     * Reopened from Recents, the activity gets the link that first launched it again, which must not play it again.
     */
    private fun handleLink(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        if (intent.isReopenedFromRecents()) return
        intent.dataString?.let { url ->
            if (!episodeShareLinkOpener.open(url)) watchPhoneLinkOpener.open(url)
        }
    }

    private fun handleReadingReminder(intent: Intent?) {
        if (intent == null || intent.isReopenedFromRecents()) return
        // Why: a tap on the widget carries its day the same way.
        if (intent.getTodayWidgetStateOrNull() != null) return
        intent.getReminderDayOrNull()?.let { location ->
            NotificationManagerCompat.from(this).cancel(READING_REMINDER_NOTIFICATION_ID)
            lifecycleScope.launch { openReminderDay(location) }
        }
    }

    private fun handleTodayWidget(intent: Intent?) {
        if (intent == null || intent.isReopenedFromRecents()) return
        intent.getTodayWidgetStateOrNull()?.let { state ->
            lifecycleScope.launch {
                openTodayWidget(
                    state = state,
                    day = intent.getReminderDayOrNull(),
                )
            }
        }
    }

    private fun Intent.isReopenedFromRecents(): Boolean = flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent?.shouldOpenBibleVersionManager().orFalse()) {
            trackEvent(
                name = AnalyticsEventNames.NOTIFICATION_OPENED,
                params = mapOf(AnalyticsParams.TYPE to NotificationAnalyticsType.VERSION_DOWNLOAD_COMPLETE),
            )
            viewModel.navigator.navigate(BibleVersionSelectorRoute)
        }
    }

    // Why: this notice only opens the app, and a recreated or reopened activity keeps the intent it was opened with.
    private fun handleWatchConnectedNotice(intent: Intent?) {
        if (intent == null || intent.isReopenedFromRecents()) return
        if (!intent.getBooleanExtra(WatchConnectedNotice.EXTRA_IS_WATCH_CONNECTED, false)) return
        trackEvent(
            name = AnalyticsEventNames.NOTIFICATION_OPENED,
            params = mapOf(AnalyticsParams.TYPE to NotificationAnalyticsType.WATCH_CONNECTED),
        )
    }

    // Why: `adb shell am start --es test_account pro` opens a debug build signed in; any other build ignores it.
    private fun handleTestAccount(intent: Intent?) {
        // Why: read first, so a launch without it, as every launch of a shipped app is, builds nothing of the sign-in.
        val accountName = intent?.getLaunchTestAccountName() ?: return
        signInToTestAccountAtLaunch(accountName)
    }

    private fun Intent.shouldOpenBibleVersionManager(): Boolean =
        getBooleanExtra(AndroidBibleVersionDownloadNotifier.EXTRA_NAVIGATE_TO_BIBLE_VERSIONS, false)

    @OptIn(ExperimentalComposeUiApi::class)
    private fun Modifier.exposeTestTagsToUiAutomator(): Modifier = semantics { testTagsAsResourceId = true }

    private fun getStatusBarStyle(isAppInDarkTheme: Boolean): SystemBarStyle = SystemBarStyle.run {
        val color = Color.Transparent.toArgb()
        if (isAppInDarkTheme) {
            dark(color)
        } else {
            light(color, color)
        }
    }
}
