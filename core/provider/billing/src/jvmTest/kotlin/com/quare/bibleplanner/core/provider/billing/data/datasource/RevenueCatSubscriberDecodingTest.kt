package com.quare.bibleplanner.core.provider.billing.data.datasource

import com.quare.bibleplanner.core.date.LocalDateTimeProvider
import com.quare.bibleplanner.core.provider.billing.data.config.DesktopBillingConfig
import com.quare.bibleplanner.core.provider.billing.data.dto.TEST_APP_USER_ID
import com.quare.bibleplanner.core.provider.billing.data.dto.TEST_MONTHLY_PRODUCT_ID
import com.quare.bibleplanner.core.provider.billing.data.dto.TEST_REQUEST_DATE_MILLIS
import com.quare.bibleplanner.core.provider.billing.data.mapper.EpochMillisMapper
import com.quare.bibleplanner.core.provider.billing.data.mapper.ProEntitlementMapper
import com.quare.bibleplanner.core.provider.billing.data.mapper.PurchaseStoreMapper
import com.quare.bibleplanner.core.provider.billing.data.mapper.SubscriptionStatusMapper
import com.quare.bibleplanner.core.provider.billing.domain.model.PRO_ENTITLEMENT_ID
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.core.provider.billing.mapper.ManagementUrlMapper
import com.quare.bibleplanner.core.provider.billing.mapper.ProPlanTypeMapper
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Instant

internal class RevenueCatSubscriberDecodingTest {
    private val statusMapper = SubscriptionStatusMapper(
        localDateTimeProvider = LocalDateTimeProvider { timestamp ->
            Instant.fromEpochMilliseconds(timestamp).toLocalDateTime(TimeZone.UTC)
        },
        proPlanTypeMapper = ProPlanTypeMapper(),
        proEntitlementMapper = ProEntitlementMapper(EpochMillisMapper()),
        epochMillisMapper = EpochMillisMapper(),
        purchaseStoreMapper = PurchaseStoreMapper(),
        managementUrlMapper = ManagementUrlMapper(),
    )
    private val proWithoutOptionalFields =
        """
        {
          "request_date_ms": $TEST_REQUEST_DATE_MILLIS,
          "subscriber": {
            "entitlements": {
              "$PRO_ENTITLEMENT_ID": {
                "product_identifier": "$TEST_MONTHLY_PRODUCT_ID",
                "expires_date": "2099-01-06T22:23:11Z"
              }
            },
            "subscriptions": {
              "$TEST_MONTHLY_PRODUCT_ID": {
                "store": "rc_billing"
              }
            },
            "original_app_user_id": "$TEST_APP_USER_ID"
          }
        }
        """.trimIndent()

    private val proWithManagementUrls =
        """
        {
          "request_date": "2026-07-24T22:27:34Z",
          "request_date_ms": $TEST_REQUEST_DATE_MILLIS,
          "subscriber": {
            "entitlements": {
              "$PRO_ENTITLEMENT_ID": {
                "product_identifier": "$TEST_MONTHLY_PRODUCT_ID",
                "purchase_date": "2026-01-06T21:23:11Z",
                "expires_date": "2099-01-06T22:23:11Z",
                "grace_period_expires_date": null
              }
            },
            "first_seen": "2026-01-06T21:20:00Z",
            "management_url": "$CUSTOMER_URL",
            "non_subscriptions": {},
            "original_app_user_id": "$TEST_APP_USER_ID",
            "subscriptions": {
              "$TEST_MONTHLY_PRODUCT_ID": {
                "billing_issues_detected_at": null,
                "expires_date": "2099-01-06T22:23:11Z",
                "is_sandbox": false,
                "management_url": "$SUBSCRIPTION_URL",
                "period_type": "normal",
                "store": "rc_billing",
                "unsubscribe_detected_at": null
              }
            }
          }
        }
        """.trimIndent()

    private val proWithNullManagementUrls =
        """
        {
          "request_date_ms": $TEST_REQUEST_DATE_MILLIS,
          "subscriber": {
            "entitlements": {
              "$PRO_ENTITLEMENT_ID": {
                "product_identifier": "$TEST_MONTHLY_PRODUCT_ID",
                "purchase_date": "2026-01-06T21:23:11Z",
                "expires_date": "2099-01-06T22:23:11Z",
                "grace_period_expires_date": null
              }
            },
            "management_url": null,
            "original_app_user_id": "$TEST_APP_USER_ID",
            "subscriptions": {
              "$TEST_MONTHLY_PRODUCT_ID": {
                "billing_issues_detected_at": null,
                "management_url": null,
                "store": "app_store",
                "unsubscribe_detected_at": null
              }
            }
          }
        }
        """.trimIndent()

    private val freeWithoutManagementUrl =
        """
        {
          "request_date_ms": $TEST_REQUEST_DATE_MILLIS,
          "subscriber": {
            "entitlements": {},
            "subscriptions": {},
            "original_app_user_id": "$TEST_APP_USER_ID"
          }
        }
        """.trimIndent()
    private lateinit var httpClient: HttpClient
    private lateinit var dataSource: RevenueCatRestDataSourceImpl

    @AfterTest
    fun tearDown() {
        httpClient.close()
    }

    @Test
    fun `GIVEN a pro subscriber without a management url at either level WHEN fetching it THEN both are null`() =
        runTest {
            // Given
            prepareScenario(responseBody = proWithoutOptionalFields)

            // When
            val subscriber = dataSource.getSubscriber().subscriber

            // Then
            assertNull(subscriber.managementUrl)
            assertNull(subscriber.subscriptions.getValue(TEST_MONTHLY_PRODUCT_ID).managementUrl)
        }

    @Test
    fun `GIVEN a pro subscriber without the optional fields WHEN mapping it THEN is Pro without a management url`() =
        runTest {
            // Given
            prepareScenario(responseBody = proWithoutOptionalFields)

            // When
            val status = statusMapper.map(dataSource.getSubscriber())

            // Then
            val pro = assertIs<SubscriptionStatus.Pro>(status)
            assertNull(pro.managementUrl)
            assertEquals(
                expected = PurchaseStore.WEB,
                actual = pro.store,
            )
        }

    @Test
    fun `GIVEN a pro subscriber with a management url at both levels WHEN fetching it THEN exposes each of them`() =
        runTest {
            // Given
            prepareScenario(responseBody = proWithManagementUrls)

            // When
            val subscriber = dataSource.getSubscriber().subscriber

            // Then
            assertEquals(
                expected = CUSTOMER_URL,
                actual = subscriber.managementUrl,
            )
            assertEquals(
                expected = SUBSCRIPTION_URL,
                actual = subscriber.subscriptions.getValue(TEST_MONTHLY_PRODUCT_ID).managementUrl,
            )
        }

    @Test
    fun `GIVEN a pro subscriber with both management urls WHEN mapping it THEN is Pro with the subscription one`() =
        runTest {
            // Given
            prepareScenario(responseBody = proWithManagementUrls)

            // When
            val status = statusMapper.map(dataSource.getSubscriber())

            // Then
            val pro = assertIs<SubscriptionStatus.Pro>(status)
            assertEquals(
                expected = SUBSCRIPTION_URL,
                actual = pro.managementUrl,
            )
        }

    @Test
    fun `GIVEN a pro subscriber with null management urls WHEN mapping it THEN is Pro without a management url`() =
        runTest {
            // Given
            prepareScenario(responseBody = proWithNullManagementUrls)

            // When
            val status = statusMapper.map(dataSource.getSubscriber())

            // Then
            val pro = assertIs<SubscriptionStatus.Pro>(status)
            assertNull(pro.managementUrl)
        }

    @Test
    fun `GIVEN a subscriber without purchases nor a management url WHEN mapping it THEN is Free`() = runTest {
        // Given
        prepareScenario(responseBody = freeWithoutManagementUrl)

        // When
        val status = statusMapper.map(dataSource.getSubscriber())

        // Then
        assertEquals(
            expected = SubscriptionStatus.Free,
            actual = status,
        )
    }

    private fun prepareScenario(responseBody: String) {
        val engine = MockEngine(
            MockEngineConfig().apply {
                dispatcher = Dispatchers.Unconfined
                addHandler {
                    respond(
                        content = responseBody,
                        headers = headersOf(
                            name = HttpHeaders.ContentType,
                            value = "application/json",
                        ),
                    )
                }
            },
        )
        httpClient = createRevenueCatHttpClient(
            config = DesktopBillingConfig(
                apiKey = "rc-web-key",
                purchaseLink = "",
            ),
            engine = engine,
        )
        dataSource = RevenueCatRestDataSourceImpl(
            httpClient = httpClient,
            getAppUserId = { TEST_APP_USER_ID },
        )
    }

    private companion object {
        const val SUBSCRIPTION_URL = "https://pay.rev.cat/subscription"
        const val CUSTOMER_URL = "https://pay.rev.cat/customer"
    }
}
