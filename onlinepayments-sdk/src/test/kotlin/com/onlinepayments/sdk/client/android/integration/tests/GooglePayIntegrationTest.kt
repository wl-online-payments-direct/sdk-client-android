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

package com.onlinepayments.sdk.client.android.integration.tests

import android.content.Context
import android.os.Looper
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.core.view.isNotEmpty
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wallet.IsReadyToPayRequest
import com.google.android.gms.wallet.PaymentsClient
import com.google.android.gms.wallet.Wallet
import com.onlinepayments.sdk.client.android.domain.Constants
import com.onlinepayments.sdk.client.android.domain.exceptions.ConfigurationException
import com.onlinepayments.sdk.client.android.domain.exceptions.GooglePayException
import com.onlinepayments.sdk.client.android.domain.exceptions.SdkException
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayConfig
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayPaymentResult
import com.onlinepayments.sdk.client.android.domain.paymentRequest.PaymentRequest
import com.onlinepayments.sdk.client.android.facade.googlePay.GooglePayComponent
import com.onlinepayments.sdk.client.android.facade.listeners.GooglePayEventListener
import com.onlinepayments.sdk.client.android.integration.BaseIntegrationTest
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * Integration tests for Google Pay with a fake Google Pay client and the real payment product 320.
 */
class GooglePayIntegrationTest : BaseIntegrationTest() {
    private val config = GooglePayConfig("TestPSPID", "Test Merchant")
    private val readyToPayRequests = mutableListOf<JSONObject>()
    private val errors = mutableListOf<SdkException>()
    private var isReadyToPay = true
    private var throwInListener = false

    private lateinit var activity: ComponentActivity
    private lateinit var container: FrameLayout

    private val listener = object : GooglePayEventListener {
        override fun onPaymentSuccess(result: GooglePayPaymentResult) = Unit

        override fun onPaymentError(exception: SdkException) {
            errors.add(exception)

            if (throwInListener) {
                error("Listener error")
            }
        }
    }

    @BeforeTest
    fun setUpGooglePay() {
        val paymentsClient = mockk<PaymentsClient>()
        every { paymentsClient.isReadyToPay(any()) } answers {
            readyToPayRequests.add(JSONObject(firstArg<IsReadyToPayRequest>().toJson()))
            Tasks.forResult(isReadyToPay)
        }

        mockkStatic(Wallet::class)
        every { Wallet.getPaymentsClient(any<Context>(), any()) } returns paymentsClient

        activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        container = FrameLayout(activity)
    }

    @AfterTest
    fun tearDownGooglePay() {
        unmockkStatic(Wallet::class)
    }

    @Test
    fun `mount shows the Google Pay button with the networks the API returned`() = runBlocking {
        val networks = sdk.getPaymentProduct(Constants.PAYMENT_PRODUCT_ID_GOOGLEPAY, paymentContext)
            .paymentProduct320SpecificData?.networks.orEmpty()

        sdk.googlePay(activity, config, listener).mount(container, paymentContext)
        waitUntil { container.isNotEmpty() || errors.isNotEmpty() }

        val cardParameters = readyToPayRequests.first().getJSONArray("allowedPaymentMethods").getJSONObject(0)
            .getJSONObject("parameters")
        val requestedNetworks = cardParameters.getJSONArray("allowedCardNetworks")

        assertTrue(errors.isEmpty(), "No error expected, got: ${errors.firstOrNull()?.message}")
        assertEquals(1, container.childCount)
        assertTrue(networks.isNotEmpty(), "Payment product 320 should have networks")
        assertEquals(networks, List(requestedNetworks.length()) { requestedNetworks.getString(it) })
    }

    @Test
    fun `unmount removes the Google Pay button from the container`() {
        val googlePay = mountGooglePay()

        googlePay.unmount()

        assertEquals(0, container.childCount)
    }

    @Test
    fun `mount sends NOT_AVAILABLE when Google Pay is not available on the device`() {
        isReadyToPay = false

        mountGooglePay()

        assertEquals("NOT_AVAILABLE", assertIs<GooglePayException>(errors.single()).metadata?.get("reason"))
        assertEquals(0, container.childCount)
    }

    @Test
    fun `mount sends a ConfigurationException for an invalid configuration`() {
        mountGooglePay(GooglePayConfig("", "Test Merchant"))

        assertIs<ConfigurationException>(errors.single())
        assertEquals("The GooglePayConfig parameter 'pspid' is mandatory.", errors.single().message)
        assertEquals(0, container.childCount)
    }

    @Test
    fun `mount still sends the error when the listener throws`() {
        isReadyToPay = false
        throwInListener = true

        mountGooglePay()

        assertIs<GooglePayException>(errors.single())
        assertEquals(0, container.childCount)
    }

    @Test
    fun `encryptPaymentRequest encrypts a payment request for product 320 with the Google Pay token`() = runBlocking {
        val paymentProduct = sdk.getPaymentProduct(Constants.PAYMENT_PRODUCT_ID_GOOGLEPAY, paymentContext)
        val paymentRequest = PaymentRequest(paymentProduct)
        paymentRequest.setValue("encryptedPaymentData", GOOGLE_PAY_TOKEN)

        val encryptedRequest = sdk.encryptPaymentRequest(paymentRequest)

        assertEquals(5, encryptedRequest.encryptedCustomerInput.split(".").size)
    }

    private fun mountGooglePay(googlePayConfig: GooglePayConfig = config): GooglePayComponent {
        val googlePay = sdk.googlePay(activity, googlePayConfig, listener)

        googlePay.mount(container, paymentContext)
        waitUntil { container.isNotEmpty() || errors.isNotEmpty() }

        return googlePay
    }

    /**
     * Runs the main looper until the condition is met, while the SDK calls the real API in the background.
     */
    private fun waitUntil(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + TIMEOUT_IN_MILLISECONDS

        while (!condition() && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(POLL_INTERVAL_IN_MILLISECONDS)
        }

        shadowOf(Looper.getMainLooper()).idle()
    }

    private companion object {
        private const val TIMEOUT_IN_MILLISECONDS = 20_000L
        private const val POLL_INTERVAL_IN_MILLISECONDS = 50L
        private const val GOOGLE_PAY_TOKEN =
            "{\"signature\":\"MEUCIQDexampleSignature\",\"protocolVersion\":\"ECv2\"," +
                "\"signedMessage\":\"{\\\"encryptedMessage\\\":\\\"example\\\"}\"}"
    }
}
