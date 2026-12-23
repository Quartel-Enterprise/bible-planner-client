package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.installattribution.domain.model.InstallCampaign
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.GetAppInstanceId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SyncBillingUserIdUseCaseTest {
    private val billingUserAccount = FakeBillingUserAccount()

    @Test
    fun `GIVEN an authenticated user WHEN syncing THEN logs in with the user id`() = runTest {
        // Given
        val useCase = createUseCase(userId = "user-1")

        // When
        backgroundScope.launch { useCase() }
        runCurrent()

        // Then
        assertEquals(listOf("user-1"), billingUserAccount.loggedInUserIds)
        assertEquals(0, billingUserAccount.logOutCount)
    }

    @Test
    fun `GIVEN no authenticated user WHEN syncing THEN logs out`() = runTest {
        // Given
        val useCase = createUseCase(userId = null)

        // When
        backgroundScope.launch { useCase() }
        runCurrent()

        // Then
        assertEquals(emptyList(), billingUserAccount.loggedInUserIds)
        assertEquals(1, billingUserAccount.logOutCount)
    }

    @Test
    fun `GIVEN an app instance id WHEN syncing THEN attaches it after the identity change`() = runTest {
        // Given
        val useCase = createUseCase(
            userId = "user-1",
            appInstanceId = "abc123",
        )

        // When
        backgroundScope.launch { useCase() }
        runCurrent()

        // Then
        assertEquals("abc123", billingUserAccount.firebaseAppInstanceIds.single())
    }

    @Test
    fun `GIVEN analytics has no app instance id WHEN syncing THEN clears the attribute`() = runTest {
        // Given
        val useCase = createUseCase(
            userId = "user-1",
            appInstanceId = null,
        )

        // When
        backgroundScope.launch { useCase() }
        runCurrent()

        // Then
        assertNull(billingUserAccount.firebaseAppInstanceIds.single())
    }

    @Test
    fun `GIVEN an install campaign WHEN syncing THEN attaches it to the customer`() = runTest {
        // Given
        val campaign = InstallCampaign(
            source = "download_page",
            name = "getsemani-folder",
        )
        val useCase = createUseCase(
            userId = "user-1",
            installCampaign = campaign,
        )

        // When
        backgroundScope.launch { useCase() }
        runCurrent()

        // Then
        assertEquals(listOf(campaign), billingUserAccount.installCampaigns)
    }

    @Test
    fun `GIVEN an install campaign WHEN signing in and out THEN attaches it to each customer`() = runTest {
        // Given
        val userId = MutableStateFlow<String?>(null)
        val useCase = createUseCase(
            userId = userId,
            installCampaign = InstallCampaign(
                source = "download_page",
                name = "getsemani-folder",
            ),
        )
        backgroundScope.launch { useCase() }
        runCurrent()

        // When
        userId.value = "user-1"
        runCurrent()
        userId.value = null
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(
                "logOut",
                "campaign getsemani-folder",
                "logIn user-1",
                "campaign getsemani-folder",
                "logOut",
                "campaign getsemani-folder",
            ),
            actual = billingUserAccount.calls,
        )
    }

    @Test
    fun `GIVEN no install campaign WHEN syncing THEN attaches none`() = runTest {
        // Given
        val useCase = createUseCase(
            userId = "user-1",
            installCampaign = null,
        )

        // When
        backgroundScope.launch { useCase() }
        runCurrent()

        // Then
        assertEquals(emptyList(), billingUserAccount.installCampaigns)
    }

    private fun createUseCase(
        userId: String?,
        appInstanceId: String? = "app-instance-id",
        installCampaign: InstallCampaign? = null,
    ): SyncBillingUserIdUseCase = createUseCase(
        userId = MutableStateFlow(userId),
        appInstanceId = appInstanceId,
        installCampaign = installCampaign,
    )

    private fun createUseCase(
        userId: MutableStateFlow<String?>,
        appInstanceId: String? = "app-instance-id",
        installCampaign: InstallCampaign? = null,
    ): SyncBillingUserIdUseCase = SyncBillingUserIdUseCase(
        observeSettledUserId = { userId },
        getAppInstanceId = GetAppInstanceId { appInstanceId },
        getInstallCampaign = { installCampaign },
        billingUserAccount = billingUserAccount,
    )

    private class FakeBillingUserAccount : BillingUserAccount {
        val loggedInUserIds = mutableListOf<String>()
        val firebaseAppInstanceIds = mutableListOf<String?>()
        val calls = mutableListOf<String>()
        val installCampaigns = mutableListOf<InstallCampaign>()
        var logOutCount = 0

        override suspend fun logIn(userId: String) {
            loggedInUserIds += userId
            calls += "logIn $userId"
        }

        override suspend fun logOut() {
            logOutCount++
            calls += "logOut"
        }

        override fun setFirebaseAppInstanceId(firebaseAppInstanceId: String?) {
            firebaseAppInstanceIds += firebaseAppInstanceId
        }

        override fun setInstallCampaign(
            source: String?,
            name: String,
        ) {
            installCampaigns += InstallCampaign(
                source = source,
                name = name,
            )
            calls += "campaign $name"
        }
    }
}
