package com.quare.bibleplanner.tools.agentcli.session

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.AppViewModel
import com.quare.bibleplanner.core.chapterstudy.domain.usecase.ObserveStudyPaneOpen
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.navigation.StudyPaneSupport
import com.quare.bibleplanner.core.model.route.ChapterStudyNavRoute
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarMessage
import com.quare.bibleplanner.core.presentation.snackbar.resolveText
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackDestination
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.tools.agentcli.catalog.RouteCatalog
import com.quare.bibleplanner.tools.agentcli.catalog.ScreenCatalog
import com.quare.bibleplanner.tools.agentcli.json.StateEncoder
import com.quare.bibleplanner.tools.agentcli.log.LogKind
import com.quare.bibleplanner.tools.agentcli.log.SessionLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

/*
 * Why: everything here runs on Dispatchers.Main, like the composition that drives AppBackStack in
 * the app, so the ViewModels see the same threading they see on a device.
 */
class AgentSession(
    private val routeCatalog: RouteCatalog,
    private val screenCatalog: ScreenCatalog,
    private val entryFactory: EntryFactory,
    private val navigator: Navigator,
    private val snackbarController: AppSnackbarController,
    private val trackDestination: TrackDestination,
    private val observeStudyPaneOpen: ObserveStudyPaneOpen,
    private val log: SessionLog,
    private val encoder: StateEncoder,
    private val timeSource: TimeSource,
    private val isWide: Boolean,
) {
    private val pollInterval = 20.milliseconds
    private val appBackStack = AppBackStack()
    private val entries = LinkedHashMap<NavKey, HeadlessEntry>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val studyPaneSupport = if (isWide) StudyPaneSupport.TOGGLEABLE else StudyPaneSupport.UNAVAILABLE
    private val shownReports = mutableMapOf<NavKey, Boolean>()
    private var isStudyPaneShown = false
    private var shownRoute: NavKey? = null
    lateinit var appEntry: HeadlessEntry
        private set

    val stack: List<NavKey>
        get() = appBackStack.entries.value

    val topEntry: HeadlessEntry
        get() = entries.getValue(stack.last())

    // Why: while its pane is open the study companion shares the screen with the day or chapter under it.
    val visibleViewModels: List<HeadlessViewModel>
        get() {
            return visibleRoutes.flatMap { route -> entries.getValue(route).viewModels }
        }

    private val visibleRoutes: List<NavKey>
        get() {
            val isStudyBeside = isStudyPaneShown && appBackStack.hasStudyCompanionOnTop
            return if (isStudyBeside) stack.takeLast(2) else stack.takeLast(1)
        }

    suspend fun start(initialRoute: NavKey) {
        appEntry = entryFactory.create(
            route = null,
            parameter = null,
            viewModelClasses = screenCatalog.appViewModels,
        )
        appEntry.viewModels
            .map(HeadlessViewModel::viewModel)
            .filterIsInstance<AppViewModel>()
            .forEach(AppViewModel::onAppForegrounded)
        // Why: read before the first screen, or a first command would run as if a pane kept open were closed.
        isStudyPaneShown = studyPaneSupport.isPaneShown(isPaneOpen = observeStudyPaneOpen().first())
        updateStack { appBackStack.restore(listOf(initialRoute)) }
        scope.launch { observeStudyPaneOpen().collect(::updateStudyPane) }
        scope.launch {
            navigator.commands.collect { command ->
                runCatching { execute(command) }.onFailure { error ->
                    log.record(
                        kind = LogKind.LOG,
                        source = "Navigator",
                        payload = buildJsonObject {
                            put("severity", JsonPrimitive("Error"))
                            put("message", JsonPrimitive("could not show ${command::class.simpleName}"))
                            put("error", JsonPrimitive(error.toString()))
                        },
                    )
                }
            }
        }
        scope.launch {
            snackbarController.messages.collect { message ->
                log.record(
                    kind = LogKind.SNACKBAR,
                    source = "AppSnackbarController",
                    payload = encodeSnackbar(message),
                )
            }
        }
    }

    private fun updateStudyPane(isPaneOpen: Boolean) {
        val isShown = studyPaneSupport.isPaneShown(isPaneOpen)
        if (isShown == isStudyPaneShown) return
        isStudyPaneShown = isShown
        entries
            .filterKeys { route -> route is ChapterStudyNavRoute }
            .forEach { (route, entry) ->
                entry.viewModels.forEach { viewModel -> viewModel.reportWidthClass(isLaidOutWide(route)) }
            }
        updateStack {
            appBackStack.updateLayout(
                isStudyPaneShown = isShown,
                isClosingStudyPane = !isShown,
            )
        }
    }

    // Why: on a wide window whose pane is closed the chapter study is a page over the reader, as in the apps.
    private fun isLaidOutWide(route: NavKey): Boolean = if (route is ChapterStudyNavRoute) isStudyPaneShown else isWide

    fun reset(initialRoute: NavKey) {
        updateStack { appBackStack.restore(listOf(initialRoute)) }
    }

    suspend fun awaitSettled(
        quiet: Duration,
        timeout: Duration,
    ): Boolean {
        val start = timeSource.markNow()
        while (start.elapsedNow() < timeout) {
            delay(pollInterval)
            if (log.lastActivity.elapsedNow() >= quiet) return true
        }
        return false
    }

    fun execute(command: NavigationCommand) {
        updateStack { appBackStack.execute(command) }
        log.record(
            kind = LogKind.NAVIGATION,
            source = "Navigator",
            payload = buildJsonObject {
                put(
                    "command",
                    encoder.encode(
                        value = command,
                        maxItems = 0,
                    ),
                )
                put(
                    "stack",
                    JsonPrimitive(
                        stack.joinToString(
                            separator = " > ",
                            transform = routeCatalog::nameOf,
                        ),
                    ),
                )
            },
        )
    }

    /*
     * Why: a screen opens only once all its ViewModels were built. When one fails, the stack and every
     * open screen stay as they were (the forward history is dropped), and the error answers the command.
     */
    private fun updateStack(change: () -> Unit) {
        val previousBackStack = stack
        change()
        // Why: while its pane is open the app opens the study beside the chapter on screen.
        appBackStack.updateLayout(
            isStudyPaneShown = isStudyPaneShown,
            isClosingStudyPane = false,
        )
        runCatching(::createMissingEntries).onFailure { error ->
            appBackStack.restore(previousBackStack)
            throw error
        }
        val backStack = stack
        entries.keys
            .filter { route -> route !in backStack }
            .forEach { route ->
                entries.remove(route)?.close()
                shownReports.remove(route)
            }
        reportShownScreens()
        val top = backStack.lastOrNull()
        if (top != null && top != shownRoute) {
            shownRoute = top
            trackDestination(top)
        }
    }

    // Why: screens tell their ViewModels when another page covers them, from the composition, which doesn't exist here.
    private fun reportShownScreens() {
        val shown = visibleRoutes
        entries.toMap().forEach { (route, entry) ->
            val isShown = route in shown
            if (shownReports.put(route, isShown) != isShown) {
                entry.viewModels.forEach { viewModel -> viewModel.reportShown(isShown) }
            }
        }
    }

    private fun createMissingEntries() {
        val created = LinkedHashMap<NavKey, HeadlessEntry>()
        runCatching {
            stack.filter { route -> route !in entries }.forEach { route ->
                created[route] = entryFactory
                    .create(
                        route = route,
                        parameter = screenCatalog.parameterFor(route),
                        viewModelClasses = screenCatalog.viewModelsFor(route::class),
                    ).also { entry ->
                        entry.viewModels.forEach { viewModel ->
                            viewModel.reportWidthClass(isLaidOutWide(route))
                            viewModel.reportStudyPaneSupport(studyPaneSupport)
                        }
                    }
            }
        }.onFailure { error ->
            created.values.forEach(HeadlessEntry::close)
            throw error
        }
        entries += created
    }

    /*
     * Why: a shared screen's message carries its string key and reads its copy only as it shows, so it is logged with
     * its key and the text it resolves to.
     */
    private suspend fun encodeSnackbar(message: AppSnackbarMessage): JsonElement = when (message) {
        is AppSnackbarMessage.Resource -> buildJsonObject {
            put("@type", JsonPrimitive("Resource"))
            put("@string", JsonPrimitive(message.key))
            put("text", JsonPrimitive(message.resolveTextOrError()))
            put("isDismissible", JsonPrimitive(message.isDismissible))
        }

        is AppSnackbarMessage.Text -> encoder.encode(
            value = message,
            maxItems = 0,
        )
    }

    // Why: a copy that fails to load is logged as the error, like the encoder does, instead of ending the collector.
    private suspend fun AppSnackbarMessage.resolveTextOrError(): String = suspendRunCatching { resolveText() }
        .getOrElse { error -> "<error: $error>" }
}
