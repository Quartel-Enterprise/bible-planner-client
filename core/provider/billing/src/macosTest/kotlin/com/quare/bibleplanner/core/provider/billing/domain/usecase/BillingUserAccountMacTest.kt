package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.data.storekit.FakeMacStoreBilling
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class BillingUserAccountMacTest {
    private lateinit var macStoreBilling: FakeMacStoreBilling
    private lateinit var billingUserAccount: BillingUserAccountMac

    @BeforeTest
    fun setUp() {
        macStoreBilling = FakeMacStoreBilling()
        billingUserAccount = BillingUserAccountMac(macStoreBilling)
    }

    @Test
    fun `GIVEN a signed in user WHEN logging in THEN logs RevenueCat in with the user id`() = runTest {
        // Given
        val userId = "supabase-user-id"

        // When
        billingUserAccount.logIn(userId)

        // Then
        assertEquals(
            expected = listOf("supabase-user-id"),
            actual = macStoreBilling.loggedInUserIds,
        )
    }

    @Test
    fun `GIVEN a signed in user WHEN logging out THEN logs RevenueCat out`() = runTest {
        // When
        billingUserAccount.logOut()

        // Then
        assertEquals(
            expected = 1,
            actual = macStoreBilling.logOutCount,
        )
    }

    @Test
    fun `GIVEN a Firebase app instance id WHEN setting it THEN hands it to RevenueCat`() {
        // Given
        val firebaseAppInstanceId = "firebase-instance"

        // When
        billingUserAccount.setFirebaseAppInstanceId(firebaseAppInstanceId)

        // Then
        assertEquals(
            expected = listOf<String?>("firebase-instance"),
            actual = macStoreBilling.firebaseAppInstanceIds,
        )
    }

    @Test
    fun `GIVEN no Firebase app instance id WHEN setting it THEN hands null to RevenueCat`() {
        // Given
        val firebaseAppInstanceId: String? = null

        // When
        billingUserAccount.setFirebaseAppInstanceId(firebaseAppInstanceId)

        // Then
        assertEquals(
            expected = listOf<String?>(null),
            actual = macStoreBilling.firebaseAppInstanceIds,
        )
    }
}
