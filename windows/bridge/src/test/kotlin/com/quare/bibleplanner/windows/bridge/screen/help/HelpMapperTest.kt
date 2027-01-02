package com.quare.bibleplanner.windows.bridge.screen.help

import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.provider.platform.domain.model.RatingStore
import com.quare.bibleplanner.core.user.domain.model.UserModel
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.connectwatch.presentation.model.ConnectWatchStatus
import com.quare.bibleplanner.feature.connectwatch.presentation.model.ConnectWatchUiAction
import com.quare.bibleplanner.feature.connectwatch.presentation.model.ConnectWatchUiEvent
import com.quare.bibleplanner.feature.connectwatch.presentation.model.ConnectWatchUiState
import com.quare.bibleplanner.feature.contactsupport.domain.model.SupportAccountStatusModel
import com.quare.bibleplanner.feature.contactsupport.presentation.model.ContactSupportUiAction
import com.quare.bibleplanner.feature.contactsupport.presentation.model.ContactSupportUiEvent
import com.quare.bibleplanner.feature.contactsupport.presentation.model.ContactSupportUiState
import com.quare.bibleplanner.feature.mobileapp.presentation.model.MobileAppUiAction
import com.quare.bibleplanner.feature.mobileapp.presentation.model.MobileAppUiEvent
import kotlinx.coroutines.test.runTest
import software.quare.loadable.Loadable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class HelpMapperTest {
    private val mapper = HelpMapper()
    private val supportEmail = "quare.software@gmail.com"
    private val pro = SubscriptionStatus.Pro(
        planType = ProPlanType.ANNUAL,
        productIdentifier = "annual",
        purchaseTimestamp = null,
        expirationTimestamp = null,
        willRenew = true,
        store = null,
        managementUrl = null,
        failedPayment = null,
    )
    private val loggedIn = SupportAccountStatusModel.LoggedIn(
        UserModel(
            id = "user-1",
            name = "Ana",
            email = "ana@example.com",
            photo = null,
            provider = null,
            lastSignInAt = null,
            createdAt = null,
        ),
    )

    @Test
    fun `GIVEN everything loading WHEN mapping the support THEN has only the address and the version`() {
        // Given
        val state = supportState()

        // When
        val mapped = mapper.mapSupport(state)

        // Then
        assertEquals(
            SupportState(
                email = supportEmail,
                appVersion = "2.18.0",
                locale = null,
                accountEmail = null,
                isPro = null,
                hasWhatsApp = false,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a Pro account WHEN mapping the support THEN has what goes in the message`() {
        // Given
        val state = supportState(
            account = loggedIn,
            subscription = Loadable.Loaded(pro),
            language = Loadable.Loaded(Language.PORTUGUESE_BRAZIL),
        )

        // When
        val mapped = mapper.mapSupport(state)

        // Then
        assertEquals(
            SupportState(
                email = supportEmail,
                appVersion = "2.18.0",
                locale = "pt-BR",
                accountEmail = "ana@example.com",
                isPro = true,
                hasWhatsApp = false,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN nobody logged in WHEN mapping the support THEN there is no email of the account`() {
        // Given
        val states = listOf(
            SupportAccountStatusModel.Loading,
            SupportAccountStatusModel.LoggedOut,
            SupportAccountStatusModel.Error,
        ).map { account -> supportState(account = account) }

        // When
        val emails = states.map { state -> mapper.mapSupport(state).accountEmail }

        // Then
        assertEquals(listOf<String?>(null, null, null), emails)
    }

    @Test
    fun `GIVEN a free plan or no subscription information WHEN mapping the support THEN is not Pro`() {
        // Given
        val states = listOf(SubscriptionStatus.Free, null).map { status ->
            supportState(subscription = Loadable.Loaded(status))
        }

        // When
        val plans = states.map { state -> mapper.mapSupport(state).isPro }

        // Then
        assertEquals(listOf<Boolean?>(false, false), plans)
    }

    @Test
    fun `GIVEN a number of WhatsApp WHEN mapping the support THEN offers WhatsApp`() {
        // Given
        val state = supportState().copy(whatsAppNumber = "5500000000000")

        // When
        val mapped = mapper.mapSupport(state)

        // Then
        assertTrue(mapped.hasWhatsApp)
    }

    @Test
    fun `GIVEN each event of the support WHEN mapping it THEN is the one of the shared dialog`() {
        // Given
        val events = listOf(SupportEvent.Write, SupportEvent.WhatsApp, SupportEvent.Copy, SupportEvent.Cancel)

        // When
        val mapped = events.map(mapper::mapSupportEvent)

        // Then
        assertEquals(
            listOf(
                ContactSupportUiEvent.OnSendEmailClick,
                ContactSupportUiEvent.OnWhatsAppClick,
                ContactSupportUiEvent.OnCopyEmailClick,
                ContactSupportUiEvent.OnDismiss,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN each action of the support WHEN mapping it THEN writes or copies and leaves the notice out`() {
        // Given
        val actions = listOf(
            ContactSupportUiAction.OpenLink("mailto:support@example.com"),
            ContactSupportUiAction.OpenWhatsApp("https://wa.me/5500000000000?text=Hi"),
            ContactSupportUiAction.Copy("support@example.com"),
            ContactSupportUiAction.NotifyEmailCopied,
        )

        // When
        val mapped = actions.map(mapper::mapSupportActionOrNull)

        // Then
        assertEquals(
            listOf(
                SupportAction.Write("mailto:support@example.com"),
                SupportAction.WhatsApp("https://wa.me/5500000000000?text=Hi"),
                SupportAction.Copy("support@example.com"),
                null,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN each status of a whole code WHEN mapping the watch THEN tells if it can connect or is busy`() {
        // Given
        val states = ConnectWatchStatus.entries.map { status ->
            ConnectWatchUiState(
                code = "K7M2QD",
                status = status,
            )
        }

        // When
        val mapped = states.map(mapper::mapWatch)

        // Then
        assertEquals(
            listOf(
                watchState(
                    status = ConnectWatchStatus.TYPING,
                    canConnect = true,
                ),
                watchState(
                    status = ConnectWatchStatus.SENDING,
                    isBusy = true,
                ),
                watchState(
                    status = ConnectWatchStatus.CONNECTED,
                    isBusy = true,
                ),
                watchState(
                    status = ConnectWatchStatus.INVALID_CODE,
                    canConnect = true,
                ),
                watchState(
                    status = ConnectWatchStatus.TOO_MANY_ATTEMPTS,
                    canConnect = true,
                ),
                watchState(
                    status = ConnectWatchStatus.ACCOUNT_WITHOUT_EMAIL,
                    canConnect = true,
                ),
                watchState(
                    status = ConnectWatchStatus.FAILED,
                    canConnect = true,
                ),
                watchState(status = ConnectWatchStatus.OFFLINE),
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a code half typed WHEN mapping the watch THEN can not connect yet`() {
        // Given
        val state = ConnectWatchUiState(
            code = "K7M",
            status = ConnectWatchStatus.TYPING,
        )

        // When
        val mapped = mapper.mapWatch(state)

        // Then
        assertEquals(
            WatchState(
                code = "K7M",
                status = ConnectWatchStatus.TYPING,
                canConnect = false,
                isBusy = false,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN each event of the watch WHEN mapping it THEN is the one of the shared dialog`() {
        // Given
        val events = listOf(WatchEvent.ChangeCode("k7m 2qd"), WatchEvent.Connect, WatchEvent.Cancel)

        // When
        val mapped = events.map(mapper::mapWatchEvent)

        // Then
        assertEquals(
            listOf(
                ConnectWatchUiEvent.OnCodeChange("k7m 2qd"),
                ConnectWatchUiEvent.OnConnectClick,
                ConnectWatchUiEvent.OnDismiss,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a connected watch WHEN mapping the action THEN crosses with its name`() {
        // Given
        val action = ConnectWatchUiAction.NotifyConnected("A watch")

        // When
        val mapped = mapper.mapWatchAction(action)

        // Then
        assertEquals(WatchAction.Connected("A watch"), mapped)
    }

    // Why: these bytes give the characters and the padding that tell standard base64 from the one for addresses.
    @Test
    fun `GIVEN the image of the QR code WHEN mapping the mobile app THEN has it in standard base64`() = runTest {
        // Given
        val image = byteArrayOf(-5, -1)

        // When
        val mapped = mapper.mapMobileApp { image }

        // Then
        assertEquals(MobileAppState(qrCode = "+/8="), mapped)
    }

    @Test
    fun `GIVEN an image that can not be read WHEN mapping the mobile app THEN there is no QR code`() = runTest {
        // Given
        val loadQrCode: suspend () -> ByteArray = { error("No image") }

        // When
        val mapped = mapper.mapMobileApp(loadQrCode)

        // Then
        assertNull(mapped.qrCode)
    }

    @Test
    fun `GIVEN each event of the mobile app WHEN mapping it THEN opens its store or dismisses`() {
        // Given
        val events = listOf(
            MobileAppEvent.OpenStore(RatingStore.PLAY_STORE),
            MobileAppEvent.OpenStore(RatingStore.APP_STORE),
            MobileAppEvent.Cancel,
        )

        // When
        val mapped = events.map(mapper::mapMobileAppEvent)

        // Then
        assertEquals(
            listOf(
                MobileAppUiEvent.StoreClick(RatingStore.PLAY_STORE),
                MobileAppUiEvent.StoreClick(RatingStore.APP_STORE),
                MobileAppUiEvent.Dismiss,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a store to open WHEN mapping the action THEN crosses with its address`() {
        // Given
        val action = MobileAppUiAction.OpenLink("https://example.com")

        // When
        val mapped = mapper.mapMobileAppAction(action)

        // Then
        assertEquals(LinkAction.OpenLink("https://example.com"), mapped)
    }

    private fun supportState(
        account: SupportAccountStatusModel = SupportAccountStatusModel.Loading,
        subscription: Loadable<SubscriptionStatus?> = Loadable.Loading,
        language: Loadable<Language> = Loadable.Loading,
    ): ContactSupportUiState = ContactSupportUiState(
        accountStatusModel = account,
        subscriptionStatus = subscription,
        selectedLanguage = language,
        appVersion = "2.18.0",
        platform = Platform.Desktop.Windows,
        whatsAppNumber = null,
    )

    private fun watchState(
        status: ConnectWatchStatus,
        canConnect: Boolean = false,
        isBusy: Boolean = false,
    ): WatchState = WatchState(
        code = "K7M2QD",
        status = status,
        canConnect = canConnect,
        isBusy = isBusy,
    )
}
