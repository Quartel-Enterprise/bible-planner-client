package com.quare.bibleplanner.feature.subscriptiondetails.presentation.viewmodel

import com.quare.bibleplanner.core.date.toTimestampIn
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.model.route.SubscriptionDetailsNavRoute
import com.quare.bibleplanner.core.provider.ads.domain.model.RewardedAdAvailability
import com.quare.bibleplanner.core.provider.ads.domain.model.RewardedAdResult
import com.quare.bibleplanner.core.provider.ads.testing.FakeRewardedAdService
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.billing.domain.model.AppSubscriptionCatalog
import com.quare.bibleplanner.core.provider.billing.domain.model.BillingException
import com.quare.bibleplanner.core.provider.billing.domain.model.PendingPlanChange
import com.quare.bibleplanner.core.provider.billing.domain.model.PlanChangeOutcome
import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackage
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackageType
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ChangeSubscriptionPlan
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetOfferingsResultUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.GetSubscriptionStatusFlowUseCase
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObservePendingPlanChange
import com.quare.bibleplanner.core.provider.billing.domain.usecase.UndoSubscriptionPlanChange
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.PendingPlanChangeUiModel
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.PlanChangeMessage
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.PlanSwitchTiming
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.PlanSwitchUiModel
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.ProPerk
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsDialog
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiAction
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiEvent
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsUiState
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionManagement
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.toLocalDateTime
import software.quare.connectivity.NetworkConnectivityObserver
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
internal class SubscriptionDetailsViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val withinRepeatGuard = 900.milliseconds
    private val pastRepeatGuard = 1100.milliseconds
    private val purchaseDate = LocalDateTime(
        year = 2026,
        month = 1,
        day = 10,
        hour = 9,
        minute = 30,
    )
    private val expirationDate = LocalDateTime(
        year = 2027,
        month = 1,
        day = 10,
        hour = 9,
        minute = 30,
    )
    private val monthlyPackage = StorePackage(
        identifier = "\$rc_monthly",
        priceString = MONTHLY_PRICE,
        priceMicros = 9_900_000,
        title = "Monthly",
        description = "",
        type = StorePackageType.MONTHLY,
        originalObject = null,
    )
    private val annualPackage = StorePackage(
        identifier = "\$rc_annual",
        priceString = ANNUAL_PRICE,
        priceMicros = 79_900_000,
        title = "Annual",
        description = "",
        type = StorePackageType.ANNUAL,
        originalObject = null,
    )
    private val freeState = SubscriptionDetailsUiState.Free(
        perks = ProPerk.entries,
        failedPayment = null,
    )
    private val androidCatalog = FakeAppSubscriptionCatalog(
        store = PurchaseStore.PLAY_STORE,
        soldProducts = setOf(PLAY_MONTHLY_PRODUCT, PLAY_ANNUAL_PRODUCT),
    )
    private val iphoneCatalog = FakeAppSubscriptionCatalog(
        store = PurchaseStore.APP_STORE,
        soldProducts = setOf(IPHONE_MONTHLY_PRODUCT, IPHONE_ANNUAL_PRODUCT),
    )
    private val webCatalog = FakeAppSubscriptionCatalog(
        store = PurchaseStore.WEB,
        soldProducts = setOf(WEB_MONTHLY_PRODUCT, WEB_ANNUAL_PRODUCT),
    )
    private val playMonthly = proStatus(
        planType = ProPlanType.MONTHLY,
        productIdentifier = PLAY_MONTHLY_PRODUCT,
        store = PurchaseStore.PLAY_STORE,
    )
    private val iphoneMonthly = proStatus(
        planType = ProPlanType.MONTHLY,
        productIdentifier = IPHONE_MONTHLY_PRODUCT,
        store = PurchaseStore.APP_STORE,
    )
    private val playAnnual = proStatus(
        planType = ProPlanType.ANNUAL,
        productIdentifier = PLAY_ANNUAL_PRODUCT,
        store = PurchaseStore.PLAY_STORE,
    )
    private val iphoneAnnual = proStatus(
        planType = ProPlanType.ANNUAL,
        productIdentifier = IPHONE_ANNUAL_PRODUCT,
        store = PurchaseStore.APP_STORE,
    )
    private val webPortalMonthly = proStatus(
        planType = ProPlanType.MONTHLY,
        productIdentifier = WEB_MONTHLY_PRODUCT,
        store = PurchaseStore.WEB,
        managementUrl = PORTAL_URL,
    )
    private val pendingAnnual = PendingPlanChange(
        targetPlan = ProPlanType.ANNUAL,
        fromProductIdentifier = PLAY_MONTHLY_PRODUCT,
        effectiveTimestamp = expirationDate.toTimestampIn(TimeZone.UTC),
    )
    private val isOnline = MutableStateFlow(true)
    private val deviceTimeZone = MutableStateFlow<TimeZone>(TimeZone.UTC)
    private val tokyo = TimeZoneContext.System.get("Asia/Tokyo")
    private val storeSheet = CompletableDeferred<Unit>()
    private val tracked = mutableListOf<Pair<String, Map<String, Any>>>()
    private val commands = mutableListOf<NavigationCommand>()
    private val actions = mutableListOf<SubscriptionDetailsUiAction>()
    private val changeTargets = mutableListOf<ProPlanType>()
    private var undoCalls = 0
    private lateinit var statusFlow: MutableStateFlow<SubscriptionStatus?>
    private lateinit var viewModel: SubscriptionDetailsViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN the subscription status is not known yet WHEN observing the details THEN shows loading`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = null)

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(SubscriptionDetailsUiState.Loading, state)
        }

    @Test
    fun `GIVEN a free user WHEN observing the details THEN shows the free state`() = runTest(testDispatcher) {
        // Given
        prepareScenario(status = SubscriptionStatus.Free)

        // When
        val state = viewModel.uiState.value

        // Then
        assertEquals(freeState, state)
    }

    @Test
    fun `GIVEN billing is not available WHEN observing the details THEN shows the free state`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = playMonthly,
                isBillingAvailable = false,
            )

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(freeState, state)
        }

    @Test
    fun `GIVEN the subscription status was unknown WHEN a pro status arrives THEN shows the details`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = null)

            // When
            statusFlow.value = playMonthly

            // Then
            assertIs<SubscriptionDetailsUiState.Loaded>(viewModel.uiState.value)
        }

    @Test
    fun `GIVEN a monthly Google Play plan sold by this app WHEN observing THEN shows it with a switch to annual`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = playMonthly)

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(
                SubscriptionDetailsUiState.Loaded(
                    planType = ProPlanType.MONTHLY,
                    purchaseDate = purchaseDate,
                    expirationDate = expirationDate,
                    isEndless = false,
                    willRenew = true,
                    store = PurchaseStore.PLAY_STORE,
                    management = SubscriptionManagement.IN_APP,
                    hasManagePage = true,
                    planSwitch = PlanSwitchUiModel(
                        targetPlan = ProPlanType.ANNUAL,
                        targetPriceText = ANNUAL_PRICE,
                        savingsPercent = 32,
                        timing = PlanSwitchTiming.CHARGED_TODAY_DAYS_ADDED,
                    ),
                    pendingChange = null,
                    failedPayment = null,
                    isOffline = false,
                    isBusy = false,
                    dialog = null,
                    perks = ProPerk.entries,
                ),
                state,
            )
        }

    @Test
    fun `GIVEN a pro subscription WHEN it ends while the screen is open THEN shows the free state`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = playMonthly)

            // When
            statusFlow.value = SubscriptionStatus.Free

            // Then
            assertEquals(freeState, viewModel.uiState.value)
        }

    @Test
    fun `GIVEN an app without ads WHEN observing the details THEN never lists being ad-free`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = playMonthly,
                hasAds = false,
            )
            val stateWhilePro = viewModel.uiState.value

            // When
            statusFlow.value = SubscriptionStatus.Free

            // Then
            val whilePro = assertIs<SubscriptionDetailsUiState.Loaded>(stateWhilePro)
            val whileFree = assertIs<SubscriptionDetailsUiState.Free>(viewModel.uiState.value)
            val perks = listOf(ProPerk.DAY_STUDY, ProPerk.CHAT, ProPerk.LISTENING)
            assertEquals(listOf(perks, perks), listOf(whilePro.perks, whileFree.perks))
        }

    @Test
    fun `GIVEN no connection WHEN observing the details THEN shows offline`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            status = playMonthly,
            connectivity = MutableStateFlow(false),
        )

        // When
        val state = loadedState()

        // Then
        assertTrue(state.isOffline)
    }

    @Test
    fun `GIVEN connectivity has not reported yet WHEN observing the details THEN shows online`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = playMonthly,
                connectivity = MutableSharedFlow(),
            )

            // When
            val state = loadedState()

            // Then
            assertEquals(false, state.isOffline)
        }

    @Test
    fun `GIVEN a device in another time zone WHEN observing THEN shows the dates as that zone reads them`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = playMonthly,
                pendingChange = pendingAnnual,
                timeZone = tokyo,
            )

            // When
            val state = loadedState()

            // Then
            assertEquals(
                expected = listOf(
                    LocalDateTime.parse("2026-01-10T18:30"),
                    LocalDateTime.parse("2027-01-10T18:30"),
                    LocalDateTime.parse("2027-01-10T18:30"),
                ),
                actual = listOf(
                    state.purchaseDate,
                    state.expirationDate,
                    state.pendingChange?.effectiveDate,
                ),
            )
        }

    @Test
    fun `GIVEN the details are open WHEN the device moves to another time zone THEN shows the dates in the new zone`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = playMonthly,
                pendingChange = pendingAnnual,
            )

            // When
            deviceTimeZone.value = tokyo

            // Then
            val state = loadedState()
            assertEquals(
                expected = listOf(
                    LocalDateTime.parse("2026-01-10T18:30"),
                    LocalDateTime.parse("2027-01-10T18:30"),
                    LocalDateTime.parse("2027-01-10T18:30"),
                ),
                actual = listOf(
                    state.purchaseDate,
                    state.expirationDate,
                    state.pendingChange?.effectiveDate,
                ),
            )
        }

    @Test
    fun `GIVEN Pro granted by the team WHEN observing THEN shows granted without page or switch`() =
        runTest(testDispatcher) {
            // Given
            val grantedUntil = LocalDateTime(
                year = 2075,
                month = 12,
                day = 31,
                hour = 0,
                minute = 0,
            )
            prepareScenario(
                status = proStatus(
                    planType = ProPlanType.ANNUAL,
                    productIdentifier = GRANTED_PRODUCT,
                    store = null,
                    expirationDate = grantedUntil,
                ),
            )

            // When
            val state = loadedState()

            // Then
            assertEquals(
                listOf(SubscriptionManagement.GRANTED, false, null, grantedUntil, false),
                listOf(
                    state.management,
                    state.hasManagePage,
                    state.planSwitch,
                    state.expirationDate,
                    state.isEndless,
                ),
            )
        }

    @Test
    fun `GIVEN Pro granted for life WHEN observing THEN shows it as endless without a date`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = proStatus(
                    planType = ProPlanType.UNKNOWN,
                    productIdentifier = GRANTED_PRODUCT,
                    store = null,
                    expirationDate = LocalDateTime(
                        year = 2226,
                        month = 11,
                        day = 12,
                        hour = 0,
                        minute = 0,
                    ),
                ),
            )

            // When
            val state = loadedState()

            // Then
            assertEquals(
                listOf(null, true),
                listOf(state.expirationDate, state.isEndless),
            )
        }

    @Test
    fun `GIVEN a store plan ending centuries from now WHEN observing THEN keeps its date`() = runTest(testDispatcher) {
        // Given
        val farDate = LocalDateTime(
            year = 2226,
            month = 11,
            day = 12,
            hour = 0,
            minute = 0,
        )
        prepareScenario(
            status = proStatus(
                planType = ProPlanType.ANNUAL,
                productIdentifier = PLAY_ANNUAL_PRODUCT,
                store = PurchaseStore.PLAY_STORE,
                expirationDate = farDate,
            ),
        )

        // When
        val state = loadedState()

        // Then
        assertEquals(
            listOf(farDate, false),
            listOf(state.expirationDate, state.isEndless),
        )
    }

    @Test
    fun `GIVEN a Google Play plan seen on an iPhone WHEN observing THEN Google Play manages it with a page`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = playMonthly,
                catalog = iphoneCatalog,
            )

            // When
            val state = loadedState()

            // Then
            assertEquals(
                listOf(SubscriptionManagement.GOOGLE_PLAY, true, null),
                listOf(state.management, state.hasManagePage, state.planSwitch),
            )
        }

    @Test
    fun `GIVEN a Mac App Store plan seen on an iPhone WHEN observing THEN the other Apple app manages it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = proStatus(
                    planType = ProPlanType.MONTHLY,
                    productIdentifier = MAC_MONTHLY_PRODUCT,
                    store = PurchaseStore.APP_STORE,
                ),
                catalog = iphoneCatalog,
            )

            // When
            val state = loadedState()

            // Then
            assertEquals(
                listOf(SubscriptionManagement.APP_STORE_OTHER_APP, true, null),
                listOf(state.management, state.hasManagePage, state.planSwitch),
            )
        }

    @Test
    fun `GIVEN an App Store plan seen on Android WHEN observing THEN it is managed elsewhere without a page`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = iphoneAnnual,
                catalog = androidCatalog,
            )

            // When
            val state = loadedState()

            // Then
            assertEquals(
                listOf(SubscriptionManagement.APP_STORE_ELSEWHERE, false, null),
                listOf(state.management, state.hasManagePage, state.planSwitch),
            )
        }

    @Test
    fun `GIVEN an iPhone annual plan on the iPhone WHEN observing THEN offers the monthly plan at the next renewal`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = iphoneAnnual,
                catalog = iphoneCatalog,
            )

            // When
            val state = loadedState()

            // Then
            assertEquals(
                listOf(
                    SubscriptionManagement.IN_APP,
                    true,
                    PlanSwitchUiModel(
                        targetPlan = ProPlanType.MONTHLY,
                        targetPriceText = MONTHLY_PRICE,
                        savingsPercent = null,
                        timing = PlanSwitchTiming.AT_NEXT_RENEWAL,
                    ),
                ),
                listOf(state.management, state.hasManagePage, state.planSwitch),
            )
        }

    @Test
    fun `GIVEN an iPhone monthly plan on the iPhone WHEN observing THEN offers the annual plan charged today`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = iphoneMonthly,
                catalog = iphoneCatalog,
            )

            // When
            val state = loadedState()

            // Then
            assertEquals(PlanSwitchTiming.CHARGED_TODAY_REST_REFUNDED, state.planSwitch?.timing)
        }

    @Test
    fun `GIVEN a Google Play annual plan sold here WHEN observing THEN offers monthly now billed at the renewal`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = playAnnual)

            // When
            val state = loadedState()

            // Then
            assertEquals(PlanSwitchTiming.SWITCHED_NOW_BILLED_AT_RENEWAL, state.planSwitch?.timing)
        }

    @Test
    fun `GIVEN a website plan sold here with a portal WHEN observing THEN the portal manages and switches it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = webPortalMonthly,
                catalog = webCatalog,
            )

            // When
            val state = loadedState()

            // Then
            assertEquals(
                listOf(
                    SubscriptionManagement.PORTAL,
                    true,
                    PlanSwitchUiModel(
                        targetPlan = ProPlanType.ANNUAL,
                        targetPriceText = ANNUAL_PRICE,
                        savingsPercent = 32,
                        timing = PlanSwitchTiming.IN_PORTAL,
                    ),
                ),
                listOf(state.management, state.hasManagePage, state.planSwitch),
            )
        }

    @Test
    fun `GIVEN a website plan sold here without a portal WHEN observing THEN the website manages it without a page`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = webPortalMonthly.copy(managementUrl = null),
                catalog = webCatalog,
            )

            // When
            val state = loadedState()

            // Then
            assertEquals(
                listOf(SubscriptionManagement.WEBSITE, false, null),
                listOf(state.management, state.hasManagePage, state.planSwitch),
            )
        }

    @Test
    fun `GIVEN a website plan seen on Android with a portal WHEN observing THEN the website manages it with a page`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = webPortalMonthly)

            // When
            val state = loadedState()

            // Then
            assertEquals(
                listOf(SubscriptionManagement.WEBSITE, true, null),
                listOf(state.management, state.hasManagePage, state.planSwitch),
            )
        }

    @Test
    fun `GIVEN a website plan seen on Android without a portal WHEN observing THEN it has no page`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = webPortalMonthly.copy(managementUrl = null))

            // When
            val state = loadedState()

            // Then
            assertEquals(
                listOf(SubscriptionManagement.WEBSITE, false),
                listOf(state.management, state.hasManagePage),
            )
        }

    @Test
    fun `GIVEN a canceled plan sold here WHEN observing THEN offers no switch`() = runTest(testDispatcher) {
        // Given
        prepareScenario(status = playMonthly.copy(willRenew = false))

        // When
        val state = loadedState()

        // Then
        assertNull(state.planSwitch)
    }

    @Test
    fun `GIVEN a pending plan change WHEN observing THEN shows it and offers no switch`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            status = playMonthly,
            pendingChange = pendingAnnual,
        )

        // When
        val state = loadedState()

        // Then
        assertEquals(
            listOf(
                null,
                PendingPlanChangeUiModel(
                    targetPlan = ProPlanType.ANNUAL,
                    effectiveDate = expirationDate,
                ),
            ),
            listOf(state.planSwitch, state.pendingChange),
        )
    }

    @Test
    fun `GIVEN a plan of unknown duration WHEN observing THEN offers no switch`() = runTest(testDispatcher) {
        // Given
        prepareScenario(status = playMonthly.copy(planType = ProPlanType.UNKNOWN))

        // When
        val state = loadedState()

        // Then
        assertNull(state.planSwitch)
    }

    @Test
    fun `GIVEN the store prices fail to load WHEN observing THEN offers the switch without price or savings`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = playMonthly,
                offerings = Result.failure(BillingException.NetworkError()),
            )

            // When
            val state = loadedState()

            // Then
            assertEquals(
                PlanSwitchUiModel(
                    targetPlan = ProPlanType.ANNUAL,
                    targetPriceText = null,
                    savingsPercent = null,
                    timing = PlanSwitchTiming.CHARGED_TODAY_DAYS_ADDED,
                ),
                state.planSwitch,
            )
        }

    @Test
    fun `GIVEN an annual plan no cheaper than twelve months WHEN observing THEN offers the switch without savings`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = playMonthly,
                offerings = Result.success(
                    listOf(
                        monthlyPackage,
                        annualPackage.copy(priceMicros = 118_800_000),
                    ),
                ),
            )

            // When
            val state = loadedState()

            // Then
            assertNull(state.planSwitch?.savingsPercent)
        }

    @Test
    fun `GIVEN a plan switch on offer WHEN tapping switch THEN opens the plan switch confirmation`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = playMonthly)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnSwitchPlanClick)

            // Then
            assertEquals(SubscriptionDetailsDialog.CONFIRM_PLAN_SWITCH, loadedState().dialog)
        }

    @Test
    fun `GIVEN a plan switch on offer WHEN tapping switch THEN tracks the target plan`() = runTest(testDispatcher) {
        // Given
        prepareScenario(status = playMonthly)

        // When
        viewModel.onEvent(SubscriptionDetailsUiEvent.OnSwitchPlanClick)

        // Then
        assertEquals(
            listOf(mapOf<String, Any>(AnalyticsParams.SUBSCRIPTION_PLAN to "annual")),
            trackedParams(AnalyticsEventNames.SUBSCRIPTION_PLAN_SWITCH_CLICKED),
        )
    }

    @Test
    fun `GIVEN no connection WHEN tapping switch THEN opens and tracks nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            status = playMonthly,
            connectivity = MutableStateFlow(false),
        )

        // When
        viewModel.onEvent(SubscriptionDetailsUiEvent.OnSwitchPlanClick)

        // Then
        assertEquals(
            listOf(null, emptyList<Any>()),
            listOf(loadedState().dialog, trackedParams(AnalyticsEventNames.SUBSCRIPTION_PLAN_SWITCH_CLICKED)),
        )
    }

    @Test
    fun `GIVEN no plan switch on offer WHEN tapping switch THEN opens and tracks nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            status = playMonthly,
            catalog = iphoneCatalog,
        )

        // When
        viewModel.onEvent(SubscriptionDetailsUiEvent.OnSwitchPlanClick)

        // Then
        assertEquals(
            listOf(null, emptyList<Any>()),
            listOf(loadedState().dialog, trackedParams(AnalyticsEventNames.SUBSCRIPTION_PLAN_SWITCH_CLICKED)),
        )
    }

    @Test
    fun `GIVEN the store sheet of a switch is open WHEN tapping switch again THEN opens and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = playMonthly,
                isStoreSheetOpen = true,
            )
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnSwitchPlanClick)
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnConfirmPlanSwitch)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnSwitchPlanClick)

            // Then
            assertEquals(
                listOf(null, 1),
                listOf(
                    loadedState().dialog,
                    trackedParams(AnalyticsEventNames.SUBSCRIPTION_PLAN_SWITCH_CLICKED).size,
                ),
            )
        }

    @Test
    fun `GIVEN no plan switch confirmation is open WHEN confirming a switch THEN changes and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = playMonthly)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnConfirmPlanSwitch)

            // Then
            assertEquals(
                listOf(emptyList<Any>(), emptyList<Any>()),
                listOf(changeTargets, trackedParams(AnalyticsEventNames.SUBSCRIPTION_PLAN_SWITCH_CONFIRMED)),
            )
        }

    @Test
    fun `GIVEN the plan switch confirmation WHEN confirming offline THEN changes and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = playMonthly)
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnSwitchPlanClick)
            isOnline.value = false

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnConfirmPlanSwitch)

            // Then
            assertEquals(
                listOf(emptyList<Any>(), emptyList<Any>()),
                listOf(changeTargets, trackedParams(AnalyticsEventNames.SUBSCRIPTION_PLAN_SWITCH_CONFIRMED)),
            )
        }

    @Test
    fun `GIVEN the Google Play plan switch confirmation WHEN confirming THEN tracks the plan and the store`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = playMonthly)
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnSwitchPlanClick)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnConfirmPlanSwitch)

            // Then
            assertEquals(
                listOf(
                    mapOf<String, Any>(
                        AnalyticsParams.SUBSCRIPTION_PLAN to "annual",
                        AnalyticsParams.STORE to "play_store",
                    ),
                ),
                trackedParams(AnalyticsEventNames.SUBSCRIPTION_PLAN_SWITCH_CONFIRMED),
            )
        }

    @Test
    fun `GIVEN the plan switch confirmation WHEN confirming THEN asks the store for the target plan while busy`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = playMonthly,
                isStoreSheetOpen = true,
            )
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnSwitchPlanClick)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnConfirmPlanSwitch)

            // Then
            assertEquals(
                listOf(listOf(ProPlanType.ANNUAL), true, null),
                listOf(changeTargets, loadedState().isBusy, loadedState().dialog),
            )
        }

    @Test
    fun `GIVEN the store sheet of a switch is open WHEN the store answers THEN is no longer busy`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = playMonthly,
                isStoreSheetOpen = true,
            )
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnSwitchPlanClick)
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnConfirmPlanSwitch)

            // When
            storeSheet.complete(Unit)

            // Then
            assertEquals(false, loadedState().isBusy)
        }

    @Test
    fun `GIVEN the store applies the annual plan WHEN confirming THEN shows it charged today and tracks applied`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = playMonthly,
                changeResult = Result.success(PlanChangeOutcome.APPLIED),
            )
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnSwitchPlanClick)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnConfirmPlanSwitch)

            // Then
            assertEquals(
                listOf(
                    listOf(
                        SubscriptionDetailsUiAction.ShowPlanChangeMessage(
                            message = PlanChangeMessage.CHARGED_TODAY,
                            plan = ProPlanType.ANNUAL,
                            date = null,
                        ),
                    ),
                    listOf(
                        mapOf<String, Any>(
                            AnalyticsParams.SUBSCRIPTION_PLAN to "annual",
                            AnalyticsParams.RESULT to "applied",
                        ),
                    ),
                ),
                listOf(actions, trackedParams(AnalyticsEventNames.SUBSCRIPTION_PLAN_SWITCH_COMPLETED)),
            )
        }

    @Test
    fun `GIVEN Google Play applies the monthly plan WHEN confirming THEN shows it billed from renewal as applied`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = playAnnual,
                changeResult = Result.success(PlanChangeOutcome.APPLIED),
            )
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnSwitchPlanClick)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnConfirmPlanSwitch)

            // Then
            assertEquals(
                listOf(
                    listOf(
                        SubscriptionDetailsUiAction.ShowPlanChangeMessage(
                            message = PlanChangeMessage.BILLED_FROM_RENEWAL,
                            plan = ProPlanType.MONTHLY,
                            date = expirationDate,
                        ),
                    ),
                    listOf(
                        mapOf<String, Any>(
                            AnalyticsParams.SUBSCRIPTION_PLAN to "monthly",
                            AnalyticsParams.RESULT to "applied",
                        ),
                    ),
                ),
                listOf(actions, trackedParams(AnalyticsEventNames.SUBSCRIPTION_PLAN_SWITCH_COMPLETED)),
            )
        }

    @Test
    fun `GIVEN a monthly switch without a renewal date WHEN confirming THEN shows it switched without a date`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = playAnnual.copy(expirationTimestamp = null),
                changeResult = Result.success(PlanChangeOutcome.APPLIED),
            )
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnSwitchPlanClick)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnConfirmPlanSwitch)

            // Then
            assertEquals(
                listOf<SubscriptionDetailsUiAction>(
                    SubscriptionDetailsUiAction.ShowPlanChangeMessage(
                        message = PlanChangeMessage.SWITCHED_TO_MONTHLY,
                        plan = ProPlanType.MONTHLY,
                        date = null,
                    ),
                ),
                actions,
            )
        }

    @Test
    fun `GIVEN the store schedules the switch WHEN confirming THEN shows it starts at renewal and tracks it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = iphoneAnnual,
                catalog = iphoneCatalog,
                changeResult = Result.success(PlanChangeOutcome.SCHEDULED),
            )
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnSwitchPlanClick)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnConfirmPlanSwitch)

            // Then
            assertEquals(
                listOf(
                    listOf(
                        SubscriptionDetailsUiAction.ShowPlanChangeMessage(
                            message = PlanChangeMessage.STARTS_AT_RENEWAL,
                            plan = ProPlanType.MONTHLY,
                            date = expirationDate,
                        ),
                    ),
                    listOf(
                        mapOf<String, Any>(
                            AnalyticsParams.SUBSCRIPTION_PLAN to "monthly",
                            AnalyticsParams.RESULT to "scheduled",
                        ),
                    ),
                ),
                listOf(actions, trackedParams(AnalyticsEventNames.SUBSCRIPTION_PLAN_SWITCH_COMPLETED)),
            )
        }

    @Test
    fun `GIVEN the store fails the switch WHEN confirming THEN shows the failure and tracks failed`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = playMonthly,
                changeResult = Result.failure(BillingException.NetworkError()),
            )
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnSwitchPlanClick)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnConfirmPlanSwitch)

            // Then
            assertEquals(
                listOf(
                    listOf(
                        SubscriptionDetailsUiAction.ShowPlanChangeMessage(
                            message = PlanChangeMessage.FAILED,
                            plan = ProPlanType.ANNUAL,
                            date = null,
                        ),
                    ),
                    listOf(
                        mapOf<String, Any>(
                            AnalyticsParams.SUBSCRIPTION_PLAN to "annual",
                            AnalyticsParams.RESULT to "failed",
                        ),
                    ),
                ),
                listOf(actions, trackedParams(AnalyticsEventNames.SUBSCRIPTION_PLAN_SWITCH_COMPLETED)),
            )
        }

    @Test
    fun `GIVEN the user closes the store sheet WHEN confirming a switch THEN shows nothing and tracks canceled`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = playMonthly,
                changeResult = Result.failure(BillingException.UserCancelled()),
            )
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnSwitchPlanClick)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnConfirmPlanSwitch)

            // Then
            assertEquals(
                listOf(
                    emptyList<Any>(),
                    listOf(
                        mapOf<String, Any>(
                            AnalyticsParams.SUBSCRIPTION_PLAN to "annual",
                            AnalyticsParams.RESULT to "canceled",
                        ),
                    ),
                ),
                listOf(actions, trackedParams(AnalyticsEventNames.SUBSCRIPTION_PLAN_SWITCH_COMPLETED)),
            )
        }

    @Test
    fun `GIVEN the portal plan switch confirmation WHEN confirming THEN closes it and opens the portal`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = webPortalMonthly,
                catalog = webCatalog,
            )
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnSwitchPlanClick)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnConfirmPlanSwitch)

            // Then
            assertEquals(
                listOf(null, listOf(SubscriptionDetailsUiAction.OpenLink(PORTAL_URL)), emptyList<Any>()),
                listOf(loadedState().dialog, actions, changeTargets),
            )
        }

    @Test
    fun `GIVEN the portal plan switch confirmation WHEN confirming THEN tracks the plan and the web store`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = webPortalMonthly,
                catalog = webCatalog,
            )
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnSwitchPlanClick)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnConfirmPlanSwitch)

            // Then
            assertEquals(
                listOf(
                    mapOf<String, Any>(
                        AnalyticsParams.SUBSCRIPTION_PLAN to "annual",
                        AnalyticsParams.STORE to "web",
                    ),
                ),
                trackedParams(AnalyticsEventNames.SUBSCRIPTION_PLAN_SWITCH_CONFIRMED),
            )
        }

    @Test
    fun `GIVEN a pending plan change WHEN undoing it THEN asks the store while busy`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            status = playMonthly,
            pendingChange = pendingAnnual,
            isStoreSheetOpen = true,
        )

        // When
        viewModel.onEvent(SubscriptionDetailsUiEvent.OnUndoPlanChangeClick)

        // Then
        assertEquals(
            listOf(1, true),
            listOf(undoCalls, loadedState().isBusy),
        )
    }

    @Test
    fun `GIVEN an undo waits on the store WHEN undoing again THEN asks the store once`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            status = playMonthly,
            pendingChange = pendingAnnual,
            isStoreSheetOpen = true,
        )
        viewModel.onEvent(SubscriptionDetailsUiEvent.OnUndoPlanChangeClick)

        // When
        viewModel.onEvent(SubscriptionDetailsUiEvent.OnUndoPlanChangeClick)

        // Then
        assertEquals(1, undoCalls)
    }

    @Test
    fun `GIVEN the store takes the change back WHEN undoing THEN shows the current plan kept and tracks it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = playMonthly,
                pendingChange = pendingAnnual,
                undoResult = Result.success(Unit),
            )

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnUndoPlanChangeClick)

            // Then
            assertEquals(
                listOf(
                    listOf(
                        SubscriptionDetailsUiAction.ShowPlanChangeMessage(
                            message = PlanChangeMessage.UNDONE,
                            plan = ProPlanType.MONTHLY,
                            date = null,
                        ),
                    ),
                    listOf(mapOf<String, Any>(AnalyticsParams.SUBSCRIPTION_PLAN to "monthly")),
                    false,
                ),
                listOf(
                    actions,
                    trackedParams(AnalyticsEventNames.SUBSCRIPTION_PLAN_CHANGE_UNDONE),
                    loadedState().isBusy,
                ),
            )
        }

    @Test
    fun `GIVEN the store fails the undo WHEN undoing THEN shows the failure without tracking`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = playMonthly,
                pendingChange = pendingAnnual,
                undoResult = Result.failure(BillingException.NetworkError()),
            )

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnUndoPlanChangeClick)

            // Then
            assertEquals(
                listOf(
                    listOf(
                        SubscriptionDetailsUiAction.ShowPlanChangeMessage(
                            message = PlanChangeMessage.FAILED,
                            plan = ProPlanType.MONTHLY,
                            date = null,
                        ),
                    ),
                    emptyList<Any>(),
                ),
                listOf(actions, trackedParams(AnalyticsEventNames.SUBSCRIPTION_PLAN_CHANGE_UNDONE)),
            )
        }

    @Test
    fun `GIVEN the user closes the store sheet WHEN undoing THEN shows and tracks nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            status = playMonthly,
            pendingChange = pendingAnnual,
            undoResult = Result.failure(BillingException.UserCancelled()),
        )

        // When
        viewModel.onEvent(SubscriptionDetailsUiEvent.OnUndoPlanChangeClick)

        // Then
        assertEquals(
            listOf(emptyList<Any>(), emptyList<Any>(), false),
            listOf(actions, trackedParams(AnalyticsEventNames.SUBSCRIPTION_PLAN_CHANGE_UNDONE), loadedState().isBusy),
        )
    }

    @Test
    fun `GIVEN no pending plan change WHEN undoing THEN asks the store nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(status = playMonthly)

        // When
        viewModel.onEvent(SubscriptionDetailsUiEvent.OnUndoPlanChangeClick)

        // Then
        assertEquals(
            listOf(0, emptyList<Any>()),
            listOf(undoCalls, actions),
        )
    }

    @Test
    fun `GIVEN a pending plan change and no connection WHEN undoing THEN asks the store nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = playMonthly,
                pendingChange = pendingAnnual,
                connectivity = MutableStateFlow(false),
            )

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnUndoPlanChangeClick)

            // Then
            assertEquals(0, undoCalls)
        }

    @Test
    fun `GIVEN a renewing plan sold here WHEN tapping cancel THEN opens the cancel confirmation and tracks the plan`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = playMonthly)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnCancelSubscriptionClick)

            // Then
            assertEquals(
                listOf(
                    SubscriptionDetailsDialog.CONFIRM_CANCEL,
                    listOf(mapOf<String, Any>(AnalyticsParams.SUBSCRIPTION_PLAN to "monthly")),
                ),
                listOf(loadedState().dialog, trackedParams(AnalyticsEventNames.SUBSCRIPTION_CANCEL_CLICKED)),
            )
        }

    @Test
    fun `GIVEN a renewing portal plan WHEN tapping cancel THEN opens the cancel confirmation`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = webPortalMonthly,
                catalog = webCatalog,
            )

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnCancelSubscriptionClick)

            // Then
            assertEquals(SubscriptionDetailsDialog.CONFIRM_CANCEL, loadedState().dialog)
        }

    @Test
    fun `GIVEN a plan already canceled WHEN tapping cancel THEN opens and tracks nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(status = playMonthly.copy(willRenew = false))

        // When
        viewModel.onEvent(SubscriptionDetailsUiEvent.OnCancelSubscriptionClick)

        // Then
        assertEquals(
            listOf(null, emptyList<Any>()),
            listOf(loadedState().dialog, trackedParams(AnalyticsEventNames.SUBSCRIPTION_CANCEL_CLICKED)),
        )
    }

    @Test
    fun `GIVEN a plan Google Play manages elsewhere WHEN tapping cancel THEN opens and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = playMonthly,
                catalog = iphoneCatalog,
            )

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnCancelSubscriptionClick)

            // Then
            assertEquals(
                listOf(null, emptyList<Any>()),
                listOf(loadedState().dialog, trackedParams(AnalyticsEventNames.SUBSCRIPTION_CANCEL_CLICKED)),
            )
        }

    @Test
    fun `GIVEN Pro granted by the team WHEN tapping cancel THEN opens and tracks nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            status = proStatus(
                planType = ProPlanType.ANNUAL,
                productIdentifier = GRANTED_PRODUCT,
                store = null,
            ),
        )

        // When
        viewModel.onEvent(SubscriptionDetailsUiEvent.OnCancelSubscriptionClick)

        // Then
        assertEquals(
            listOf(null, emptyList<Any>()),
            listOf(loadedState().dialog, trackedParams(AnalyticsEventNames.SUBSCRIPTION_CANCEL_CLICKED)),
        )
    }

    @Test
    fun `GIVEN no connection WHEN tapping cancel THEN opens and tracks nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            status = playMonthly,
            connectivity = MutableStateFlow(false),
        )

        // When
        viewModel.onEvent(SubscriptionDetailsUiEvent.OnCancelSubscriptionClick)

        // Then
        assertEquals(
            listOf(null, emptyList<Any>()),
            listOf(loadedState().dialog, trackedParams(AnalyticsEventNames.SUBSCRIPTION_CANCEL_CLICKED)),
        )
    }

    @Test
    fun `GIVEN the store sheet of a switch is open WHEN tapping cancel THEN opens and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = playMonthly,
                isStoreSheetOpen = true,
            )
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnSwitchPlanClick)
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnConfirmPlanSwitch)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnCancelSubscriptionClick)

            // Then
            assertEquals(
                listOf(null, emptyList<Any>()),
                listOf(loadedState().dialog, trackedParams(AnalyticsEventNames.SUBSCRIPTION_CANCEL_CLICKED)),
            )
        }

    @Test
    fun `GIVEN the Google Play cancel confirmation WHEN confirming THEN closes it and opens the Play subscription`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = playMonthly)
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnCancelSubscriptionClick)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnConfirmCancel)

            // Then
            assertEquals(
                listOf(
                    null,
                    listOf(SubscriptionDetailsUiAction.OpenLink(PLAY_SUBSCRIPTION_URL)),
                    listOf(mapOf<String, Any>(AnalyticsParams.STORE to "play_store")),
                ),
                listOf(
                    loadedState().dialog,
                    actions,
                    trackedParams(AnalyticsEventNames.SUBSCRIPTION_CANCEL_CONFIRMED),
                ),
            )
        }

    @Test
    fun `GIVEN the App Store cancel confirmation WHEN confirming THEN opens the Apple subscriptions sheet`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = iphoneAnnual,
                catalog = iphoneCatalog,
            )
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnCancelSubscriptionClick)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnConfirmCancel)

            // Then
            assertEquals(
                listOf(
                    listOf(SubscriptionDetailsUiAction.OpenAppleSubscriptions),
                    listOf(mapOf<String, Any>(AnalyticsParams.STORE to "app_store")),
                ),
                listOf(actions, trackedParams(AnalyticsEventNames.SUBSCRIPTION_CANCEL_CONFIRMED)),
            )
        }

    @Test
    fun `GIVEN the portal cancel confirmation WHEN confirming THEN opens the portal`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            status = webPortalMonthly,
            catalog = webCatalog,
        )
        viewModel.onEvent(SubscriptionDetailsUiEvent.OnCancelSubscriptionClick)

        // When
        viewModel.onEvent(SubscriptionDetailsUiEvent.OnConfirmCancel)

        // Then
        assertEquals(
            listOf(
                listOf(SubscriptionDetailsUiAction.OpenLink(PORTAL_URL)),
                listOf(mapOf<String, Any>(AnalyticsParams.STORE to "web")),
            ),
            listOf(actions, trackedParams(AnalyticsEventNames.SUBSCRIPTION_CANCEL_CONFIRMED)),
        )
    }

    @Test
    fun `GIVEN no cancel confirmation is open WHEN confirming the cancel THEN opens and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = playMonthly)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnConfirmCancel)

            // Then
            assertEquals(
                listOf(emptyList<Any>(), emptyList<Any>()),
                listOf(actions, trackedParams(AnalyticsEventNames.SUBSCRIPTION_CANCEL_CONFIRMED)),
            )
        }

    @Test
    fun `GIVEN the cancel confirmation WHEN keeping Pro THEN closes it and tracks the plan kept`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = playMonthly)
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnCancelSubscriptionClick)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnKeepProClick)

            // Then
            assertEquals(
                listOf(
                    null,
                    listOf(mapOf<String, Any>(AnalyticsParams.SUBSCRIPTION_PLAN to "monthly")),
                    emptyList<Any>(),
                ),
                listOf(loadedState().dialog, trackedParams(AnalyticsEventNames.SUBSCRIPTION_CANCEL_KEPT), actions),
            )
        }

    @Test
    fun `GIVEN the plan switch confirmation WHEN keeping Pro THEN keeps it open and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = playMonthly)
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnSwitchPlanClick)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnKeepProClick)

            // Then
            assertEquals(
                listOf(SubscriptionDetailsDialog.CONFIRM_PLAN_SWITCH, emptyList<Any>()),
                listOf(loadedState().dialog, trackedParams(AnalyticsEventNames.SUBSCRIPTION_CANCEL_KEPT)),
            )
        }

    @Test
    fun `GIVEN the plan switch confirmation WHEN dismissing it THEN closes it and tracks which one`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = playMonthly)
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnSwitchPlanClick)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnDialogDismiss)

            // Then
            assertEquals(
                listOf(
                    null,
                    listOf(mapOf<String, Any>(AnalyticsParams.CONFIRMATION to "confirm_plan_switch")),
                ),
                listOf(loadedState().dialog, trackedParams(AnalyticsEventNames.SUBSCRIPTION_CONFIRMATION_DISMISSED)),
            )
        }

    @Test
    fun `GIVEN the cancel confirmation WHEN dismissing it THEN closes it and tracks which one`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = playMonthly)
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnCancelSubscriptionClick)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnDialogDismiss)

            // Then
            assertEquals(
                listOf(
                    null,
                    listOf(mapOf<String, Any>(AnalyticsParams.CONFIRMATION to "confirm_cancel")),
                ),
                listOf(loadedState().dialog, trackedParams(AnalyticsEventNames.SUBSCRIPTION_CONFIRMATION_DISMISSED)),
            )
        }

    @Test
    fun `GIVEN no confirmation is open WHEN dismissing a dialog THEN tracks nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(status = playMonthly)

        // When
        viewModel.onEvent(SubscriptionDetailsUiEvent.OnDialogDismiss)

        // Then
        assertEquals(emptyList<Any>(), trackedParams(AnalyticsEventNames.SUBSCRIPTION_CONFIRMATION_DISMISSED))
    }

    @Test
    fun `GIVEN a Google Play plan seen on an iPhone WHEN managing it THEN opens its Play page and tracks the store`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = playMonthly,
                catalog = iphoneCatalog,
            )

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnManageSubscriptionClick)

            // Then
            assertEquals(
                listOf(
                    listOf(SubscriptionDetailsUiAction.OpenLink(PLAY_SUBSCRIPTION_URL)),
                    listOf(mapOf<String, Any>(AnalyticsParams.STORE to "play_store")),
                ),
                listOf(actions, trackedParams(AnalyticsEventNames.SUBSCRIPTION_MANAGE_CLICKED)),
            )
        }

    @Test
    fun `GIVEN a Mac App Store plan seen on an iPhone WHEN managing it THEN opens the Apple subscriptions sheet`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = proStatus(
                    planType = ProPlanType.MONTHLY,
                    productIdentifier = MAC_MONTHLY_PRODUCT,
                    store = PurchaseStore.APP_STORE,
                ),
                catalog = iphoneCatalog,
            )

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnManageSubscriptionClick)

            // Then
            assertEquals(
                listOf(
                    listOf(SubscriptionDetailsUiAction.OpenAppleSubscriptions),
                    listOf(mapOf<String, Any>(AnalyticsParams.STORE to "app_store")),
                ),
                listOf(actions, trackedParams(AnalyticsEventNames.SUBSCRIPTION_MANAGE_CLICKED)),
            )
        }

    @Test
    fun `GIVEN a website plan seen on Android with a portal WHEN managing it THEN opens the portal`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = webPortalMonthly)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnManageSubscriptionClick)

            // Then
            assertEquals(
                listOf(
                    listOf(SubscriptionDetailsUiAction.OpenLink(PORTAL_URL)),
                    listOf(mapOf<String, Any>(AnalyticsParams.STORE to "web")),
                ),
                listOf(actions, trackedParams(AnalyticsEventNames.SUBSCRIPTION_MANAGE_CLICKED)),
            )
        }

    @Test
    fun `GIVEN an App Store plan seen on Android WHEN managing it THEN opens and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = iphoneAnnual)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnManageSubscriptionClick)

            // Then
            assertEquals(
                listOf(emptyList<Any>(), emptyList<Any>()),
                listOf(actions, trackedParams(AnalyticsEventNames.SUBSCRIPTION_MANAGE_CLICKED)),
            )
        }

    @Test
    fun `GIVEN a website plan without a portal WHEN managing it THEN opens and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = webPortalMonthly.copy(managementUrl = null))

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnManageSubscriptionClick)

            // Then
            assertEquals(
                listOf(emptyList<Any>(), emptyList<Any>()),
                listOf(actions, trackedParams(AnalyticsEventNames.SUBSCRIPTION_MANAGE_CLICKED)),
            )
        }

    @Test
    fun `GIVEN Pro granted by the team WHEN managing it THEN opens and tracks nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            status = proStatus(
                planType = ProPlanType.ANNUAL,
                productIdentifier = GRANTED_PRODUCT,
                store = null,
            ),
        )

        // When
        viewModel.onEvent(SubscriptionDetailsUiEvent.OnManageSubscriptionClick)

        // Then
        assertEquals(
            listOf(emptyList<Any>(), emptyList<Any>()),
            listOf(actions, trackedParams(AnalyticsEventNames.SUBSCRIPTION_MANAGE_CLICKED)),
        )
    }

    @Test
    fun `GIVEN a canceled Google Play plan sold here WHEN managing it THEN opens its Play page to reactivate it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = playMonthly.copy(willRenew = false))

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnManageSubscriptionClick)

            // Then
            assertEquals(
                listOf<SubscriptionDetailsUiAction>(SubscriptionDetailsUiAction.OpenLink(PLAY_SUBSCRIPTION_URL)),
                actions,
            )
        }

    @Test
    fun `GIVEN a canceled iPhone plan on the iPhone WHEN managing it THEN opens the Apple subscriptions sheet`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = iphoneAnnual.copy(willRenew = false),
                catalog = iphoneCatalog,
            )

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnManageSubscriptionClick)

            // Then
            assertEquals(
                listOf<SubscriptionDetailsUiAction>(SubscriptionDetailsUiAction.OpenAppleSubscriptions),
                actions,
            )
        }

    @Test
    fun `GIVEN a page was just opened WHEN managing again right away THEN opens and tracks it once`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = playMonthly)
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnManageSubscriptionClick)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnManageSubscriptionClick)

            // Then
            assertEquals(
                listOf(1, 1),
                listOf(actions.size, trackedParams(AnalyticsEventNames.SUBSCRIPTION_MANAGE_CLICKED).size),
            )
        }

    @Test
    fun `GIVEN a page opened under a second ago WHEN managing again THEN opens and tracks it once`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = playMonthly)
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnManageSubscriptionClick)
            advanceTimeBy(withinRepeatGuard)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnManageSubscriptionClick)

            // Then
            assertEquals(
                listOf(1, 1),
                listOf(actions.size, trackedParams(AnalyticsEventNames.SUBSCRIPTION_MANAGE_CLICKED).size),
            )
        }

    @Test
    fun `GIVEN a page opened over a second ago WHEN managing again THEN opens and tracks it again`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = playMonthly)
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnManageSubscriptionClick)
            advanceTimeBy(pastRepeatGuard)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnManageSubscriptionClick)

            // Then
            assertEquals(
                listOf(2, 2),
                listOf(actions.size, trackedParams(AnalyticsEventNames.SUBSCRIPTION_MANAGE_CLICKED).size),
            )
        }

    @Test
    fun `GIVEN the cancel confirmation just opened the store WHEN managing right away THEN opens nothing more`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = playMonthly)
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnCancelSubscriptionClick)
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnConfirmCancel)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnManageSubscriptionClick)

            // Then
            assertEquals(
                listOf<SubscriptionDetailsUiAction>(SubscriptionDetailsUiAction.OpenLink(PLAY_SUBSCRIPTION_URL)),
                actions,
            )
        }

    @Test
    fun `GIVEN a free user WHEN tapping see Pro THEN the paywall replaces the subscription details`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = SubscriptionStatus.Free)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnSeeProClick)

            // Then
            assertEquals(
                listOf<NavigationCommand>(
                    NavigationCommand.NavigateReplacingTop(PaywallNavRoute(PaywallEntrySource.SUBSCRIPTION_DETAILS)),
                ),
                commands,
            )
        }

    @Test
    fun `GIVEN see Pro was tapped WHEN the closing page reports its dismissal THEN pops nothing more`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = SubscriptionStatus.Free)
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnSeeProClick)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.Dismiss)

            // Then
            assertEquals(
                listOf<NavigationCommand>(
                    NavigationCommand.NavigateReplacingTop(PaywallNavRoute(PaywallEntrySource.SUBSCRIPTION_DETAILS)),
                ),
                commands,
            )
        }

    @Test
    fun `GIVEN a free user WHEN tapping see Pro THEN the tap is tracked once`() = runTest(testDispatcher) {
        // Given
        prepareScenario(status = SubscriptionStatus.Free)

        // When
        viewModel.onEvent(SubscriptionDetailsUiEvent.OnSeeProClick)

        // Then
        assertEquals(listOf(AnalyticsEventNames.SUBSCRIPTION_DETAILS_SEE_PRO_CLICKED), tracked.map { it.first })
    }

    @Test
    fun `GIVEN the details WHEN dismissing THEN tracks the dismissal and navigates back`() = runTest(testDispatcher) {
        // Given
        prepareScenario(status = playMonthly)

        // When
        viewModel.onEvent(SubscriptionDetailsUiEvent.Dismiss)

        // Then
        assertEquals(
            listOf(
                listOf(AnalyticsEventNames.SUBSCRIPTION_DETAILS_DISMISSED),
                listOf(NavigationCommand.NavigateBackFrom(SubscriptionDetailsNavRoute)),
            ),
            listOf(tracked.map { it.first }, commands),
        )
    }

    @Test
    fun `GIVEN the details were dismissed WHEN dismissing again THEN tracks and navigates back once`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = playMonthly)
            viewModel.onEvent(SubscriptionDetailsUiEvent.Dismiss)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.Dismiss)

            // Then
            assertEquals(
                listOf(
                    listOf(AnalyticsEventNames.SUBSCRIPTION_DETAILS_DISMISSED),
                    listOf(NavigationCommand.NavigateBackFrom(SubscriptionDetailsNavRoute)),
                ),
                listOf(tracked.map { it.first }, commands),
            )
        }

    @Test
    fun `GIVEN the details were dismissed WHEN managing the subscription THEN opens and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = playMonthly)
            viewModel.onEvent(SubscriptionDetailsUiEvent.Dismiss)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnManageSubscriptionClick)

            // Then
            assertEquals(
                listOf(emptyList<Any>(), emptyList<Any>()),
                listOf(actions, trackedParams(AnalyticsEventNames.SUBSCRIPTION_MANAGE_CLICKED)),
            )
        }

    @Test
    fun `GIVEN the details were dismissed WHEN tapping switch THEN opens and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = playMonthly)
            viewModel.onEvent(SubscriptionDetailsUiEvent.Dismiss)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnSwitchPlanClick)

            // Then
            assertEquals(
                listOf(null, emptyList<Any>()),
                listOf(loadedState().dialog, trackedParams(AnalyticsEventNames.SUBSCRIPTION_PLAN_SWITCH_CLICKED)),
            )
        }

    @Test
    fun `GIVEN the plan switch confirmation WHEN a cancel from another device arrives THEN it closes for good`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = playMonthly)
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnSwitchPlanClick)

            // When
            statusFlow.value = playMonthly.copy(willRenew = false)
            val whileCanceled = loadedState().dialog
            statusFlow.value = playMonthly

            // Then
            assertEquals(
                listOf(null, null),
                listOf(whileCanceled, loadedState().dialog),
            )
        }

    @Test
    fun `GIVEN the cancel confirmation WHEN confirming after going offline THEN opens and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(status = playMonthly)
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnCancelSubscriptionClick)
            isOnline.value = false

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnConfirmCancel)

            // Then
            assertEquals(
                listOf(emptyList<Any>(), emptyList<Any>()),
                listOf(actions, trackedParams(AnalyticsEventNames.SUBSCRIPTION_CANCEL_CONFIRMED)),
            )
        }

    @Test
    fun `GIVEN no connection WHEN managing a Google Play plan seen elsewhere THEN opens and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = playMonthly,
                catalog = webCatalog,
            )
            isOnline.value = false

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnManageSubscriptionClick)

            // Then
            assertEquals(
                listOf(emptyList<Any>(), emptyList<Any>()),
                listOf(actions, trackedParams(AnalyticsEventNames.SUBSCRIPTION_MANAGE_CLICKED)),
            )
        }

    @Test
    fun `GIVEN a page just opened WHEN confirming a portal switch right away THEN tracks no confirmation`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                status = webPortalMonthly,
                catalog = webCatalog,
            )
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnCancelSubscriptionClick)
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnConfirmCancel)
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnSwitchPlanClick)

            // When
            viewModel.onEvent(SubscriptionDetailsUiEvent.OnConfirmPlanSwitch)

            // Then
            assertEquals(
                listOf(listOf(SubscriptionDetailsUiAction.OpenLink(PORTAL_URL)), emptyList<Any>()),
                listOf(actions, trackedParams(AnalyticsEventNames.SUBSCRIPTION_PLAN_SWITCH_CONFIRMED)),
            )
        }

    @Test
    fun `GIVEN a free user WHEN tapping see Pro twice THEN tracks one tap`() = runTest(testDispatcher) {
        // Given
        prepareScenario(status = SubscriptionStatus.Free)
        viewModel.onEvent(SubscriptionDetailsUiEvent.OnSeeProClick)

        // When
        viewModel.onEvent(SubscriptionDetailsUiEvent.OnSeeProClick)

        // Then
        assertEquals(
            expected = 1,
            actual = trackedParams(AnalyticsEventNames.SUBSCRIPTION_DETAILS_SEE_PRO_CLICKED).size,
        )
    }

    private fun loadedState(): SubscriptionDetailsUiState.Loaded = assertIs(viewModel.uiState.value)

    private fun trackedParams(name: String): List<Map<String, Any>> = tracked
        .filter { (trackedName, _) -> trackedName == name }
        .map { (_, params) -> params }

    private fun proStatus(
        planType: ProPlanType,
        productIdentifier: String,
        store: PurchaseStore?,
        managementUrl: String? = null,
        expirationDate: LocalDateTime = this.expirationDate,
    ): SubscriptionStatus.Pro = SubscriptionStatus.Pro(
        planType = planType,
        productIdentifier = productIdentifier,
        purchaseTimestamp = purchaseDate.toTimestampIn(TimeZone.UTC),
        expirationTimestamp = expirationDate.toTimestampIn(TimeZone.UTC),
        willRenew = true,
        store = store,
        managementUrl = managementUrl,
        failedPayment = null,
    )

    private fun TestScope.prepareScenario(
        status: SubscriptionStatus?,
        catalog: AppSubscriptionCatalog = androidCatalog,
        isBillingAvailable: Boolean = true,
        hasAds: Boolean = true,
        pendingChange: PendingPlanChange? = null,
        offerings: Result<List<StorePackage>> = Result.success(listOf(monthlyPackage, annualPackage)),
        connectivity: Flow<Boolean> = isOnline,
        changeResult: Result<PlanChangeOutcome> = Result.success(PlanChangeOutcome.APPLIED),
        undoResult: Result<Unit> = Result.success(Unit),
        isStoreSheetOpen: Boolean = false,
        timeZone: TimeZone = TimeZone.UTC,
    ) {
        deviceTimeZone.value = timeZone
        statusFlow = MutableStateFlow(status)
        val navigator = Navigator()
        backgroundScope.launch { navigator.commands.collect(commands::add) }
        viewModel = SubscriptionDetailsViewModel(
            navigator = navigator,
            changeSubscriptionPlan = ChangeSubscriptionPlan { targetPlan ->
                changeTargets += targetPlan
                if (isStoreSheetOpen) storeSheet.await()
                changeResult
            },
            undoSubscriptionPlanChange = UndoSubscriptionPlanChange {
                undoCalls++
                if (isStoreSheetOpen) storeSheet.await()
                undoResult
            },
            appSubscriptionCatalog = catalog,
            localDateTimeProvider = { timestamp ->
                Instant.fromEpochMilliseconds(timestamp).toLocalDateTime(deviceTimeZone.value)
            },
            currentTimestampProvider = { purchaseDate.toTimestampIn(TimeZone.UTC) },
            platform = Platform.Android,
            getPaymentPageUrl = { status -> PAYMENT_PAGE_URL.takeIf { status != SubscriptionStatus.Free } },
            rewardedAdService = FakeRewardedAdService(
                isSupported = hasAds,
                showResult = RewardedAdResult.Dismissed,
                availability = RewardedAdAvailability.IDLE,
            ),
            getSubscriptionStatusFlow = GetSubscriptionStatusFlowUseCase { statusFlow }.takeIf { isBillingAvailable },
            getOfferings = GetOfferingsResultUseCase { offerings },
            observePendingPlanChange = ObservePendingPlanChange {
                MutableStateFlow(pendingChange)
            },
            observeSystemTimeZone = { deviceTimeZone },
            networkConnectivityObserver = NetworkConnectivityObserver { connectivity },
            trackEvent = TrackEvent { name, params -> tracked += name to params },
        )
        backgroundScope.launch { viewModel.uiAction.collect(actions::add) }
        backgroundScope.launch { viewModel.uiState.collect {} }
    }

    private companion object {
        const val PAYMENT_PAGE_URL = "https://example.com/payment"
        const val PLAY_MONTHLY_PRODUCT = "bibleplanner_pro:monthly"
        const val PLAY_ANNUAL_PRODUCT = "bibleplanner_pro:annual"
        const val IPHONE_MONTHLY_PRODUCT = "bibleplanner_pro_monthly"
        const val IPHONE_ANNUAL_PRODUCT = "bibleplanner_pro_annual"
        const val MAC_MONTHLY_PRODUCT = "bibleplanner_pro_mac_monthly"
        const val WEB_MONTHLY_PRODUCT = "bibleplanner_pro_web_monthly"
        const val WEB_ANNUAL_PRODUCT = "bibleplanner_pro_web_annual"
        const val GRANTED_PRODUCT = "rc_promo_pro_lifetime"
        const val MONTHLY_PRICE = "R$ 9,90"
        const val ANNUAL_PRICE = "R$ 79,90"
        const val PORTAL_URL = "https://pay.rev.cat/portal/customer-1"
        const val PLAY_SUBSCRIPTION_URL =
            "https://play.google.com/store/account/subscriptions?sku=bibleplanner_pro&package=com.quare.bibleplanner"
    }
}

private class FakeAppSubscriptionCatalog(
    override val store: PurchaseStore,
    private val soldProducts: Set<String>,
) : AppSubscriptionCatalog {
    override fun isSold(productIdentifier: String): Boolean = productIdentifier in soldProducts
}
