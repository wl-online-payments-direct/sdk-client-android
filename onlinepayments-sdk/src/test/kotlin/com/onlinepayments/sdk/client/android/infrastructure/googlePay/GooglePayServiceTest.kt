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

import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Status
import com.google.android.gms.tasks.Task
import com.google.android.gms.wallet.PaymentData
import com.onlinepayments.sdk.client.android.domain.AmountOfMoneyWithAmount
import com.onlinepayments.sdk.client.android.domain.PaymentContextWithAmount
import com.onlinepayments.sdk.client.android.domain.exceptions.GooglePayException
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayCardOptions
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayConfig
import com.onlinepayments.sdk.client.android.domain.paymentProduct.specificData.PaymentProduct320SpecificData
import com.onlinepayments.sdk.client.android.facade.listeners.GooglePayPaymentSheetCallbacks
import com.onlinepayments.sdk.client.android.infrastructure.interfaces.IGooglePayClient
import com.onlinepayments.sdk.client.android.infrastructure.providers.LoggerProvider
import com.onlinepayments.sdk.client.android.infrastructure.utils.CacheManager
import com.onlinepayments.sdk.client.android.infrastructure.utils.Logger
import io.mockk.clearAllMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class GooglePayServiceTest {
    private val specificData =
        PaymentProduct320SpecificData("worldlineingenicoogone", mutableListOf("MASTERCARD", "VISA"))
    private val paymentContext = PaymentContextWithAmount(AmountOfMoneyWithAmount(1057L, "EUR"), "NL")
    private val config = GooglePayConfig("TestPSPID", "Test Merchant")

    private lateinit var googlePayClient: IGooglePayClient
    private lateinit var googlePayService: GooglePayService

    @BeforeTest
    fun setUp() {
        clearAllMocks()

        LoggerProvider.logger = mockk<Logger>(relaxed = true)
        googlePayClient = mockk()
        googlePayService = GooglePayService(googlePayClient, CacheManager())
    }

    @AfterTest
    fun tearDown() {
        GooglePayPaymentRegistry.endPayment(null)
        LoggerProvider.reset()
    }

    @Test
    fun `isReadyToPay returns the answer of Google`() = runTest {
        coEvery { googlePayClient.isReadyToPay(any()) } returns true

        assertTrue(googlePayService.isReadyToPay(specificData))

        coEvery { googlePayClient.isReadyToPay(any()) } returns false

        assertFalse(GooglePayService(googlePayClient, CacheManager()).isReadyToPay(specificData))
    }

    @Test
    fun `isReadyToPay returns false without asking Google when the networks or the gateway are missing`() = runTest {
        assertFalse(googlePayService.isReadyToPay(PaymentProduct320SpecificData("worldlineingenicoogone", null)))
        assertFalse(googlePayService.isReadyToPay(PaymentProduct320SpecificData(null, mutableListOf("VISA"))))
        assertFalse(googlePayService.isReadyToPay(null))

        coVerify(exactly = 0) { googlePayClient.isReadyToPay(any()) }
    }

    @Test
    fun `isReadyToPay throws reason AVAILABILITY_CHECK_FAILED when Google throws`() = runTest {
        coEvery { googlePayClient.isReadyToPay(any()) } throws IllegalStateException("Google Play services missing")

        val exception = assertFailsWith<GooglePayException> { googlePayService.isReadyToPay(specificData) }

        assertEquals(GooglePayException.REASON_AVAILABILITY_CHECK_FAILED, exception.reason)
    }

    @Test
    fun `isReadyToPay caches the answer of Google but not an error`() = runTest {
        coEvery { googlePayClient.isReadyToPay(any()) } throws IllegalStateException("Temporary error") andThen true

        assertFailsWith<GooglePayException> { googlePayService.isReadyToPay(specificData) }
        assertTrue(googlePayService.isReadyToPay(specificData))
        assertTrue(googlePayService.isReadyToPay(specificData))

        coVerify(exactly = 2) { googlePayClient.isReadyToPay(any()) }
    }

    @Test
    fun `isReady asks Google again with the full request when cards are restricted`() = runTest {
        val requests = mutableListOf<JSONObject>()
        coEvery { googlePayClient.isReadyToPay(capture(requests)) } returns true

        val isReady = googlePayService.isReady(
            specificData,
            paymentContext,
            config.copy(cards = GooglePayCardOptions(allowsCredit = false)),
            null
        )
        val cardParameters = requests[1].getJSONArray("allowedPaymentMethods").getJSONObject(0)
            .getJSONObject("parameters")

        assertTrue(isReady)
        assertEquals(2, requests.size)
        assertFalse(cardParameters.getBoolean("allowCreditCards"))
    }

    @Test
    fun `getAllowedPaymentMethods throws a GooglePayException with reason NOT_AVAILABLE when Google Pay is not available`() =
        runTest {
            coEvery { googlePayClient.isReadyToPay(any()) } returns false

            val exception = assertFailsWith<GooglePayException> {
                googlePayService.getAllowedPaymentMethods(specificData, paymentContext, config, null)
            }

            assertEquals("Google Pay is not available for this session.", exception.message)
            assertEquals("NOT_AVAILABLE", exception.metadata?.get("reason"))
        }

    @Test
    fun `getAllowedPaymentMethods throws reason TIMEOUT when Google does not answer in time`() = runTest {
        coEvery { googlePayClient.isReadyToPay(any()) } coAnswers { delay(Long.MAX_VALUE).let { true } }

        val exception = assertFailsWith<GooglePayException> {
            googlePayService.getAllowedPaymentMethods(specificData, paymentContext, config, null)
        }

        assertEquals(GooglePayException.REASON_TIMEOUT, exception.reason)
    }

    @Test
    fun `getAllowedPaymentMethods keeps the status code of Google when the availability check fails`() = runTest {
        coEvery { googlePayClient.isReadyToPay(any()) } throws ApiException(Status(CommonStatusCodes.DEVELOPER_ERROR))

        val exception = assertFailsWith<GooglePayException> {
            googlePayService.getAllowedPaymentMethods(specificData, paymentContext, config, null)
        }

        assertEquals("DEVELOPER_ERROR", exception.reason)
        assertEquals(CommonStatusCodes.DEVELOPER_ERROR, exception.metadata?.get("statusCode"))
        assertIs<ApiException>(exception.cause)
    }

    @Test
    fun `getAllowedPaymentMethods throws reason AVAILABILITY_CHECK_FAILED for another error of the check`() = runTest {
        coEvery { googlePayClient.isReadyToPay(any()) } throws IllegalStateException("Google Play services missing")

        val exception = assertFailsWith<GooglePayException> {
            googlePayService.getAllowedPaymentMethods(specificData, paymentContext, config, null)
        }

        assertEquals(GooglePayException.REASON_AVAILABILITY_CHECK_FAILED, exception.reason)
        assertEquals("Google Play services missing", exception.message)
        assertIs<IllegalStateException>(exception.cause)
    }

    @Test
    fun `loadPaymentData throws the reason of the availability check`() = runTest {
        coEvery { googlePayClient.isReadyToPay(any()) } throws IllegalStateException("Temporary error")

        val exception = assertFailsWith<GooglePayException> {
            googlePayService.loadPaymentData(specificData, paymentContext, config, null)
        }

        assertEquals(GooglePayException.REASON_AVAILABILITY_CHECK_FAILED, exception.reason)
    }

    @Test
    fun `loadPaymentData loads the payment data request and starts the active payment`() = runTest {
        val task = mockk<Task<PaymentData>>()
        coEvery { googlePayClient.isReadyToPay(any()) } returns true
        every { googlePayClient.loadPaymentData(any()) } returns task

        val callbacks = GooglePayPaymentSheetCallbacks()

        val result = googlePayService.loadPaymentData(specificData, paymentContext, config, callbacks)
        val activePayment = GooglePayPaymentRegistry.getActivePayment()

        assertSame(task, result)
        assertEquals(1057L, activePayment?.transactionState?.total)
        assertEquals(emptyList(), activePayment?.callbackIntents)
        assertSame(callbacks, activePayment?.callbacks)
        verify { googlePayClient.loadPaymentData(match { it.getJSONObject("transactionInfo").has("totalPrice") }) }
    }
}
