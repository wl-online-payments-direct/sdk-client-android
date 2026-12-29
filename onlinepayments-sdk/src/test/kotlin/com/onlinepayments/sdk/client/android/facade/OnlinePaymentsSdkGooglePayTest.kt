/*
 * Do not remove or alter the notices in this preamble.
 *
 * This software is owned by Worldline and may not be be altered, copied, reproduced, republished, uploaded, posted, transmitted or distributed in any way, without the prior written consent of Worldline.
 *
 * Copyright © 2026 Worldline and/or its affiliates.
 *
 * All rights reserved. License grant and user rights and obligations according to the applicable license agreement.
 *
 * Please contact Worldline for questions regarding license and user rights.
 */

package com.onlinepayments.sdk.client.android.facade

import androidx.test.core.app.ApplicationProvider
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.onlinepayments.sdk.client.android.domain.AmountOfMoney
import com.onlinepayments.sdk.client.android.domain.Constants
import com.onlinepayments.sdk.client.android.domain.PaymentContext
import com.onlinepayments.sdk.client.android.domain.configuration.SdkConfiguration
import com.onlinepayments.sdk.client.android.domain.configuration.SessionData
import com.onlinepayments.sdk.client.android.domain.exceptions.ResponseException
import com.onlinepayments.sdk.client.android.infrastructure.providers.LoggerProvider
import com.onlinepayments.sdk.client.android.infrastructure.utils.Logger
import com.onlinepayments.sdk.client.android.testUtil.GooglePayTestHelper
import com.onlinepayments.sdk.client.android.testUtil.GsonHelper
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class OnlinePaymentsSdkGooglePayTest {
    private val context = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val paymentContext = PaymentContext(AmountOfMoney(1298L, "EUR"), "NL", isRecurring = false)
    private lateinit var mockWebServer: MockWebServer

    @BeforeTest
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()

        GooglePayTestHelper.mockGooglePay(isReadyToPay = true)

        LoggerProvider.logger = mockk<Logger>(relaxed = true)
    }

    @AfterTest
    fun tearDown() {
        mockWebServer.shutdown()
        LoggerProvider.reset()
        GooglePayTestHelper.unmockGooglePay()
    }

    @Test
    fun `getBasicPaymentProducts keeps Google Pay when called from the main thread`() = runTest {
        enqueuePaymentProducts(createPaymentProducts())

        val productIds = getSdk().getBasicPaymentProducts(paymentContext).paymentProducts.map { it.id }

        assertTrue(Constants.PAYMENT_PRODUCT_ID_GOOGLEPAY in productIds)
    }

    @Test
    fun `getBasicPaymentProductsSync keeps Google Pay when called from the main thread`() {
        enqueuePaymentProducts(createPaymentProducts())

        val productIds = getSdk().getBasicPaymentProductsSync(paymentContext).paymentProducts.map { it.id }

        assertTrue(Constants.PAYMENT_PRODUCT_ID_GOOGLEPAY in productIds)
    }

    @Test
    fun `getBasicPaymentProducts filters out Google Pay when Google Pay is not available`() = runTest {
        GooglePayTestHelper.mockGooglePay(isReadyToPay = false)
        enqueuePaymentProducts(createPaymentProducts())

        val productIds = getSdk().getBasicPaymentProducts(paymentContext).paymentProducts.map { it.id }

        assertFalse(Constants.PAYMENT_PRODUCT_ID_GOOGLEPAY in productIds)
        assertTrue(productIds.isNotEmpty())
    }

    @Test
    fun `getPaymentProduct throws ResponseException for Google Pay when Google Pay is not available`() = runTest {
        GooglePayTestHelper.mockGooglePay(isReadyToPay = false)
        mockWebServer.enqueue(
            MockResponse().setBody(findGooglePay(createPaymentProducts()).toString()).setResponseCode(200)
        )

        val exception = assertFailsWith<ResponseException> {
            getSdk().getPaymentProduct(Constants.PAYMENT_PRODUCT_ID_GOOGLEPAY, paymentContext)
        }

        assertEquals(404, exception.httpStatusCode)
    }

    @Test
    fun `getBasicPaymentProducts filters out Google Pay without networks`() = runTest {
        val paymentProducts = createPaymentProducts()
        findGooglePay(paymentProducts)
            .getAsJsonObject("paymentProduct320SpecificData")
            .add("networks", JsonArray())
        enqueuePaymentProducts(paymentProducts)

        val productIds = getSdk().getBasicPaymentProducts(paymentContext).paymentProducts.map { it.id }

        assertFalse(Constants.PAYMENT_PRODUCT_ID_GOOGLEPAY in productIds)
        assertTrue(productIds.isNotEmpty())
    }

    private fun createPaymentProducts(): JsonObject {
        return GsonHelper.fromResourceJson("paymentProducts.json", JsonObject::class.java)
    }

    private fun findGooglePay(paymentProducts: JsonObject): JsonObject {
        return paymentProducts.getAsJsonArray("paymentProducts")
            .map { it.asJsonObject }
            .first { it.get("id").asInt == Constants.PAYMENT_PRODUCT_ID_GOOGLEPAY }
    }

    private fun enqueuePaymentProducts(paymentProducts: JsonObject) {
        mockWebServer.enqueue(MockResponse().setBody(paymentProducts.toString()).setResponseCode(200))
    }

    private fun getSdk(): OnlinePaymentsSdk {
        val sessionData = SessionData(
            clientSessionId = "sessionId",
            customerId = "clientId",
            clientApiUrl = mockWebServer.url("/").toString(),
            assetUrl = "https://example.com"
        )

        return OnlinePaymentsSdk(sessionData, context, SdkConfiguration(false, "SDKTestApp", "AndroidSDK", false))
    }
}
