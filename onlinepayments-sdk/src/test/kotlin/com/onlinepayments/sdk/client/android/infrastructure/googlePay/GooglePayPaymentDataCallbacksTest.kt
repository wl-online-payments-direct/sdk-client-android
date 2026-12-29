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

package com.onlinepayments.sdk.client.android.infrastructure.googlePay

import com.google.android.gms.wallet.PaymentData
import com.google.android.gms.wallet.callback.IntermediatePaymentData
import com.google.android.gms.wallet.callback.OnCompleteListener
import com.google.android.gms.wallet.callback.PaymentAuthorizationResult
import com.google.android.gms.wallet.callback.PaymentDataRequestUpdate
import com.onlinepayments.sdk.client.android.domain.AmountOfMoneyWithAmount
import com.onlinepayments.sdk.client.android.domain.PaymentContextWithAmount
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayAuthorizationResult
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayCheckoutOption
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayConfig
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayDisplayItem
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayDisplayItemType
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayPaymentDataChange
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayCallbackTrigger
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayPaymentDataUpdate
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayPaymentResult
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayTotalStatus
import com.onlinepayments.sdk.client.android.facade.OnlinePaymentsSdk
import com.onlinepayments.sdk.client.android.facade.listeners.GooglePayPaymentSheetCallbacks
import com.onlinepayments.sdk.client.android.infrastructure.providers.LoggerProvider
import com.onlinepayments.sdk.client.android.infrastructure.utils.Logger
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class GooglePayPaymentDataCallbacksTest {
    private val testDispatcher = StandardTestDispatcher()
    private val paymentContext = PaymentContextWithAmount(AmountOfMoneyWithAmount(1057L, "EUR"), "NL")
    private val config = GooglePayConfig("TestPSPID", "Test Merchant", totalLabel = "Total")
    private val subtotal = GooglePayDisplayItem("Subtotal", GooglePayDisplayItemType.SUBTOTAL, 1057L)
    private var componentCallbacks: GooglePayPaymentSheetCallbacks? = null
    private val logger = mockk<Logger>(relaxed = true)

    private lateinit var originalMainDispatcher: CoroutineDispatcher
    private lateinit var paymentDataCallbacks: GooglePayPaymentDataCallbacks

    @BeforeTest
    fun setUp() {
        originalMainDispatcher = OnlinePaymentsSdk.mainDispatcher
        OnlinePaymentsSdk.mainDispatcher = testDispatcher
        LoggerProvider.logger = logger
        paymentDataCallbacks = GooglePayPaymentDataCallbacks()
    }

    @AfterTest
    fun tearDown() {
        GooglePayPaymentRegistry.endPayment(null)
        OnlinePaymentsSdk.mainDispatcher = originalMainDispatcher
        LoggerProvider.reset()
    }

    @Test
    fun `onPaymentAuthorized passes the payment result to the merchant and maps success to SUCCESS`() =
        runTest(testDispatcher) {
            var payment: GooglePayPaymentResult? = null
            registerCallbacks(
                GooglePayPaymentSheetCallbacks(onPaymentAuthorized = { result, completion ->
                    payment = result
                    completion.complete(GooglePayAuthorizationResult.success())
                })
            )
            startPayment()

            val result = authorize()

            assertEquals(TOKEN, payment?.encryptedPaymentData)
            assertEquals(1057L, payment?.total?.amount)
            assertEquals("SUCCESS", result.getString("transactionState"))
        }

    @Test
    fun `onPaymentAuthorized maps a failed result to ERROR with the merchant message`() = runTest(testDispatcher) {
        registerCallbacks(
            GooglePayPaymentSheetCallbacks(onPaymentAuthorized = { _, completion ->
                completion.complete(GooglePayAuthorizationResult.failure("The payment was declined."))
            })
        )
        startPayment()

        val result = authorize()

        assertEquals("ERROR", result.getString("transactionState"))
        assertEquals("The payment was declined.", result.getJSONObject("error").getString("message"))
    }

    @Test
    fun `onPaymentAuthorized returns the default sheet error without calling the merchant when no payment is open`() =
        runTest(testDispatcher) {
            var isCalled = false
            registerCallbacks(
                GooglePayPaymentSheetCallbacks(onPaymentAuthorized = { _, completion ->
                    isCalled = true
                    completion.complete(GooglePayAuthorizationResult.success())
                })
            )

            val result = authorize()

            assertFalse(isCalled)
            assertEquals("ERROR", result.getString("transactionState"))
            assertEquals(DEFAULT_SHEET_ERROR_MESSAGE, result.getJSONObject("error").getString("message"))
        }

    @Test
    fun `onPaymentAuthorized returns the default sheet error when the merchant callback throws`() =
        runTest(testDispatcher) {
            registerCallbacks(
                GooglePayPaymentSheetCallbacks(onPaymentAuthorized = { payment, _ ->
                    throw IllegalStateException("Merchant error for ${payment.encryptedPaymentData}")
                })
            )
            startPayment()

            val result = authorize()
            val messages = mutableListOf<String>()

            assertEquals("ERROR", result.getString("transactionState"))
            assertEquals(DEFAULT_SHEET_ERROR_MESSAGE, result.getJSONObject("error").getString("message"))
            verify { logger.e(any(), capture(messages)) }
            assertFalse(messages.any { it.contains(TOKEN) })
        }

    @Test
    fun `onPaymentDataChanged passes the mapped change to the merchant and maps the update`() =
        runTest(testDispatcher) {
            var change: GooglePayPaymentDataChange? = null
            registerCallbacks(
                GooglePayPaymentSheetCallbacks(onPaymentDataChanged = { paymentDataChange, completion ->
                    change = paymentDataChange
                    completion.complete(GooglePayPaymentDataUpdate(total = 1357L))
                })
            )
            startPayment()

            val result = changePaymentData()

            assertEquals(GooglePayCallbackTrigger.SHIPPING_ADDRESS, change?.callbackTrigger)
            assertEquals("NL", change?.shippingAddress?.countryCode)
            assertEquals("13.57", result.getJSONObject("newTransactionInfo").getString("totalPrice"))
            assertFalse(result.has("error"))
        }

    @Test
    fun `onPaymentAuthorized receives the total of the last successful update`() = runTest(testDispatcher) {
        var payment: GooglePayPaymentResult? = null
        registerCallbacks(
            GooglePayPaymentSheetCallbacks(
                onPaymentAuthorized = { result, completion ->
                    payment = result
                    completion.complete(GooglePayAuthorizationResult.success())
                },
                onPaymentDataChanged = { _, completion ->
                    completion.complete(GooglePayPaymentDataUpdate(total = 1357L))
                }
            )
        )
        startPayment()

        changePaymentData()
        authorize()

        assertEquals(1357L, payment?.total?.amount)
    }

    @Test
    fun `onPaymentDataChanged returns the default sheet error when the update sets ESTIMATED with COMPLETE_IMMEDIATE_PURCHASE`() =
        runTest(testDispatcher) {
            registerCallbacks(
                GooglePayPaymentSheetCallbacks(onPaymentDataChanged = { _, completion ->
                    completion.complete(GooglePayPaymentDataUpdate(totalStatus = GooglePayTotalStatus.ESTIMATED))
                })
            )
            startPayment(config.copy(checkoutOption = GooglePayCheckoutOption.COMPLETE_IMMEDIATE_PURCHASE))

            val result = changePaymentData()

            assertEquals("OTHER_ERROR", result.getJSONObject("error").getString("reason"))
            assertEquals(DEFAULT_SHEET_ERROR_MESSAGE, result.getJSONObject("error").getString("message"))
            assertFalse(result.has("newTransactionInfo"))
        }

    @Test
    fun `onPaymentDataChanged returns the default sheet error without calling the merchant when no payment is open`() =
        runTest(testDispatcher) {
            var isCalled = false
            registerCallbacks(
                GooglePayPaymentSheetCallbacks(onPaymentDataChanged = { _, completion ->
                    isCalled = true
                    completion.complete(GooglePayPaymentDataUpdate())
                })
            )

            val result = changePaymentData()

            assertFalse(isCalled)
            assertEquals(DEFAULT_SHEET_ERROR_MESSAGE, result.getJSONObject("error").getString("message"))
        }

    @Test
    fun `onPaymentDataChanged waits for the callbacks of the recreated component`() = runTest(testDispatcher) {
        var change: GooglePayPaymentDataChange? = null
        startPayment()

        var result: PaymentDataRequestUpdate? = null
        val listener = OnCompleteListener<PaymentDataRequestUpdate> { result = it }

        invokeCallback("onPaymentDataChanged", createIntermediatePaymentData(), listener)
        advanceTimeBy(500.milliseconds)
        runCurrent()

        assertNull(result)

        registerCallbacks(
            GooglePayPaymentSheetCallbacks(onPaymentDataChanged = { paymentDataChange, completion ->
                change = paymentDataChange
                completion.complete(GooglePayPaymentDataUpdate(total = 1357L))
            })
        )
        advanceUntilIdle()

        assertEquals(GooglePayCallbackTrigger.SHIPPING_ADDRESS, change?.callbackTrigger)
        assertEquals(
            "13.57",
            JSONObject(result!!.toJson()).getJSONObject("newTransactionInfo").getString("totalPrice")
        )
    }

    /**
     * Sets the callbacks of the component, also on the open payment, as the component does after a configuration
     * change.
     */
    private fun registerCallbacks(callbacks: GooglePayPaymentSheetCallbacks) {
        componentCallbacks = callbacks
        GooglePayPaymentRegistry.getActivePayment()?.callbacks = callbacks
    }

    private fun startPayment(paymentConfig: GooglePayConfig = config) {
        GooglePayPaymentRegistry.startPayment(
            GooglePayActivePayment(
                paymentContext = paymentContext,
                config = paymentConfig,
                callbackIntents = listOf("PAYMENT_AUTHORIZATION", "SHIPPING_ADDRESS"),
                transactionState = GooglePayTransactionState(1057L, GooglePayTotalStatus.FINAL, listOf(subtotal)),
                callbacks = componentCallbacks,
            )
        )
    }

    private fun TestScope.authorize(): JSONObject {
        var result: PaymentAuthorizationResult? = null
        val listener = OnCompleteListener<PaymentAuthorizationResult> { result = it }

        invokeCallback("onPaymentAuthorized", createPaymentData(), listener)
        advanceUntilIdle()

        return JSONObject(result!!.toJson())
    }

    private fun TestScope.changePaymentData(): JSONObject {
        var result: PaymentDataRequestUpdate? = null
        val listener = OnCompleteListener<PaymentDataRequestUpdate> { result = it }

        invokeCallback("onPaymentDataChanged", createIntermediatePaymentData(), listener)
        advanceUntilIdle()

        return JSONObject(result!!.toJson())
    }

    /**
     * Google invokes the callbacks through the protected methods of BasePaymentDataCallbacks.
     */
    private fun invokeCallback(name: String, data: Any, listener: OnCompleteListener<*>) {
        GooglePayPaymentDataCallbacks::class.java.declaredMethods
            .first { it.name == name }
            .apply { isAccessible = true }
            .invoke(paymentDataCallbacks, data, listener)
    }

    private fun createPaymentData(): PaymentData {
        val paymentData = JSONObject()
            .put("apiVersion", 2)
            .put("apiVersionMinor", 0)
            .put(
                "paymentMethodData",
                JSONObject()
                    .put("type", "CARD")
                    .put("description", "Visa •••• 1111")
                    .put("tokenizationData", JSONObject().put("type", "PAYMENT_GATEWAY").put("token", TOKEN))
            )

        return PaymentData.fromJson(paymentData.toString())
    }

    private fun createIntermediatePaymentData(): IntermediatePaymentData {
        val intermediatePaymentData = JSONObject()
            .put("apiVersion", 2)
            .put("apiVersionMinor", 0)
            .put("callbackTrigger", "SHIPPING_ADDRESS")
            .put(
                "shippingAddress",
                JSONObject()
                    .put("locality", "Amsterdam")
                    .put("administrativeArea", "NH")
                    .put("postalCode", "1012")
                    .put("countryCode", "NL")
            )

        return IntermediatePaymentData.fromJson(intermediatePaymentData.toString())
    }

    private companion object {
        private const val TOKEN = "{\"signature\":\"test\",\"protocolVersion\":\"ECv2\"}"
        private const val DEFAULT_SHEET_ERROR_MESSAGE = "The payment could not be completed. Please try again."
    }
}
