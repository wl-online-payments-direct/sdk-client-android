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

package com.onlinepayments.sdk.client.android.facade.googlePay

import android.os.Bundle
import android.os.Looper
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.contract.ActivityResultContract
import androidx.core.app.ActivityOptionsCompat
import androidx.lifecycle.Lifecycle
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Status
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wallet.PaymentData
import com.google.android.gms.wallet.contract.ApiTaskResult
import com.onlinepayments.sdk.client.android.domain.AmountOfMoneyWithAmount
import com.onlinepayments.sdk.client.android.domain.Constants
import com.onlinepayments.sdk.client.android.domain.PaymentContextWithAmount
import com.onlinepayments.sdk.client.android.domain.exceptions.ApiError
import com.onlinepayments.sdk.client.android.domain.exceptions.ConfigurationException
import com.onlinepayments.sdk.client.android.domain.exceptions.GooglePayException
import com.onlinepayments.sdk.client.android.domain.exceptions.ResponseException
import com.onlinepayments.sdk.client.android.domain.exceptions.SdkException
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayAuthorizationResult
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayConfig
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayPaymentResult
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayTotalStatus
import com.onlinepayments.sdk.client.android.domain.paymentProduct.PaymentProduct
import com.onlinepayments.sdk.client.android.domain.paymentProduct.specificData.PaymentProduct320SpecificData
import com.onlinepayments.sdk.client.android.facade.helpers.ServiceCallWrapper
import com.onlinepayments.sdk.client.android.facade.listeners.GooglePayEventListener
import com.onlinepayments.sdk.client.android.facade.listeners.GooglePayPaymentAuthorizedCallback
import com.onlinepayments.sdk.client.android.facade.listeners.GooglePayPaymentSheetCallbacks
import com.onlinepayments.sdk.client.android.infrastructure.googlePay.GooglePayActivePayment
import com.onlinepayments.sdk.client.android.infrastructure.googlePay.GooglePayPaymentRegistry
import com.onlinepayments.sdk.client.android.infrastructure.googlePay.GooglePayRequestBuilder
import com.onlinepayments.sdk.client.android.infrastructure.googlePay.GooglePayTransactionState
import com.onlinepayments.sdk.client.android.infrastructure.interfaces.IServiceFactory
import com.onlinepayments.sdk.client.android.infrastructure.providers.LoggerProvider
import com.onlinepayments.sdk.client.android.services.interfaces.IGooglePayService
import com.onlinepayments.sdk.client.android.services.interfaces.IPaymentProductService
import io.mockk.clearAllMocks
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.json.JSONException
import org.json.JSONObject
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.shadows.ShadowLog
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class GooglePayComponentTest {
    private val specificData =
        PaymentProduct320SpecificData("worldlineingenicoogone", mutableListOf("MASTERCARD", "VISA"))
    private val paymentContext = PaymentContextWithAmount(AmountOfMoneyWithAmount(1057L, "EUR"), "NL")
    private val config = GooglePayConfig("TestPSPID", "Test Merchant")
    private val sessionScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private lateinit var activityController: ActivityController<ComponentActivity>
    private lateinit var container: FrameLayout
    private lateinit var registry: TestActivityResultRegistry
    private lateinit var listener: RecordingListener
    private lateinit var paymentProductService: IPaymentProductService
    private lateinit var googlePayService: IGooglePayService
    private lateinit var serviceFactory: IServiceFactory

    @BeforeTest
    fun setUp() {
        clearAllMocks()
        ShadowLog.clear()

        activityController = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        container = FrameLayout(activityController.get())
        registry = TestActivityResultRegistry()
        listener = RecordingListener()

        val paymentProduct = mockk<PaymentProduct>()
        every { paymentProduct.paymentProduct320SpecificData } returns specificData

        paymentProductService = mockk()
        coEvery {
            paymentProductService.getPaymentProduct(Constants.PAYMENT_PRODUCT_ID_GOOGLEPAY, any(), false)
        } returns paymentProduct

        googlePayService = mockk()
        coEvery {
            googlePayService.getAllowedPaymentMethods(any(), any(), any(), any())
        } returns ALLOWED_PAYMENT_METHODS
        coEvery { googlePayService.loadPaymentData(any(), any(), any(), any()) } answers {
            GooglePayPaymentRegistry.startPayment(createActivePayment(arg(3)))
            Tasks.forResult(createPaymentData())
        }

        serviceFactory = mockk()
        every { serviceFactory.paymentProductService } returns paymentProductService
        every { serviceFactory.googlePayService } returns googlePayService
    }

    @AfterTest
    fun tearDown() {
        sessionScope.cancel()
        GooglePayPaymentRegistry.endPayment(null)
        LoggerProvider.reset()
    }

    @Test
    fun `mount shows the Google Pay button in the container when Google Pay is available`() {
        val googlePay = createComponent()

        googlePay.mount(container, paymentContext)
        idle()

        assertEquals(1, container.childCount)
        assertTrue(listener.errors.isEmpty())
    }

    @Test
    fun `mount sends a GooglePayException to onPaymentError without a button when Google Pay is not available`() {
        coEvery {
            googlePayService.getAllowedPaymentMethods(any(), any(), any(), any())
        } throws GooglePayException("Google Pay is not available for this session.", mapOf("reason" to "NOT_AVAILABLE"))
        val googlePay = createComponent()

        googlePay.mount(container, paymentContext)
        idle()

        assertEquals(0, container.childCount)
        assertIs<GooglePayException>(listener.errors.single())
        assertEquals("Google Pay is not available for this session.", listener.errors.single().message)
    }

    @Test
    fun `mount sends the platform error to onPaymentError without a button`() {
        coEvery {
            paymentProductService.getPaymentProduct(Constants.PAYMENT_PRODUCT_ID_GOOGLEPAY, any(), false)
        } throws ResponseException(
            httpStatusCode = 404,
            message = "Not Found",
            apiError = ApiError(errorId = "ERR404", errors = emptyList())
        )
        val googlePay = createComponent()

        googlePay.mount(container, paymentContext)
        idle()

        assertEquals(0, container.childCount)
        assertEquals(404, (listener.errors.single() as ResponseException).httpStatusCode)
    }

    @Test
    fun `mount replaces the button when it is called again`() {
        val googlePay = createComponent()

        googlePay.mount(container, paymentContext)
        idle()
        googlePay.mount(container, paymentContext)
        idle()

        assertEquals(1, container.childCount)
    }

    @Test
    fun `mount shows the button after a failed attempt`() {
        coEvery {
            googlePayService.getAllowedPaymentMethods(any(), any(), any(), any())
        } throws ConfigurationException("Google Pay is not available for this session.") andThen ALLOWED_PAYMENT_METHODS
        val googlePay = createComponent()

        googlePay.mount(container, paymentContext)
        idle()
        googlePay.mount(container, paymentContext)
        idle()

        assertEquals(1, container.childCount)
        assertEquals(1, listener.errors.size)
    }

    @Test
    fun `unmount removes the button and does not throw before mount or when called twice`() {
        val googlePay = createComponent()

        googlePay.unmount()
        googlePay.mount(container, paymentContext)
        idle()
        googlePay.unmount()
        googlePay.unmount()

        assertEquals(0, container.childCount)
    }

    @Test
    fun `click opens the payment sheet and forwards the success with the token and the total`() {
        registry.result = ApiTaskResult(createPaymentData(), Status.RESULT_SUCCESS)
        val googlePay = createComponent()

        mountAndClick(googlePay)

        assertEquals(1, registry.launchCount)
        assertEquals(TOKEN, listener.results.single().encryptedPaymentData)
        assertEquals(1557L, listener.results.single().total.amount)
    }

    @Test
    fun `click forwards onPaymentCancel when the customer closes the payment sheet`() {
        registry.result = ApiTaskResult(Status(CommonStatusCodes.CANCELED))
        val googlePay = createComponent()

        mountAndClick(googlePay)

        assertEquals(1, listener.cancelCount)
        assertTrue(listener.results.isEmpty())
        assertTrue(listener.errors.isEmpty())
    }

    @Test
    fun `click forwards a GooglePayException to onPaymentError for any other failure`() {
        registry.result = ApiTaskResult(Status(CommonStatusCodes.DEVELOPER_ERROR, "Invalid request"))
        val googlePay = createComponent()

        mountAndClick(googlePay)

        val exception = assertIs<GooglePayException>(listener.errors.single())
        assertEquals("Invalid request", exception.message)
    }

    @Test
    fun `click is ignored while the payment sheet is open and accepted after the outcome`() {
        val googlePay = createComponent()

        mountAndClick(googlePay)
        clickButton()

        assertEquals(1, registry.launchCount)

        registry.dispatchLastLaunch(ApiTaskResult(Status(CommonStatusCodes.CANCELED)))
        idle()
        clickButton()

        assertEquals(2, registry.launchCount)
    }

    @Test
    fun `a throwing listener does not stop the next events`() {
        registry.result = ApiTaskResult(Status(CommonStatusCodes.CANCELED))
        listener.throwOnCancel = true
        val googlePay = createComponent()

        mountAndClick(googlePay)
        clickButton()

        assertEquals(2, listener.cancelCount)
    }

    @Test
    fun `unmount ignores the outcome of a payment that is open in the payment sheet`() {
        val googlePay = createComponent()

        mountAndClick(googlePay)
        googlePay.unmount()
        registry.dispatchLastLaunch(ApiTaskResult(createPaymentData(), Status.RESULT_SUCCESS))
        idle()

        assertTrue(listener.results.isEmpty())
        assertEquals(0, listener.cancelCount)
    }

    @Test
    fun `googlePay can be created after the Activity is started`() {
        assertTrue(activityController.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))

        val googlePay = createComponent()
        googlePay.mount(container, paymentContext)
        idle()

        assertEquals(1, container.childCount)
    }

    @Test
    fun `the outcome after the Activity is recreated reaches the new component with the saved total`() {
        val googlePay = createComponent()
        mountAndClick(googlePay)

        val registryState = Bundle()
        registry.onSaveInstanceState(registryState)
        activityController.recreate()
        GooglePayPaymentRegistry.endPayment(null)

        val recreatedRegistry = TestActivityResultRegistry()
        recreatedRegistry.onRestoreInstanceState(registryState)
        recreatedRegistry.dispatchResult(
            registry.lastRequestCode,
            ApiTaskResult(createPaymentData(), Status.RESULT_SUCCESS)
        )
        val recreatedListener = RecordingListener()

        createComponent(recreatedRegistry, recreatedListener)

        assertTrue(recreatedListener.results.isEmpty())

        idle()

        assertEquals(TOKEN, recreatedListener.results.single().encryptedPaymentData)
        assertEquals(1557L, recreatedListener.results.single().total.amount)
        assertEquals("EUR", recreatedListener.results.single().total.currencyCode)
    }

    @Test
    fun `the token is not logged`() {
        LoggerProvider.reset()
        registry.result = ApiTaskResult(createPaymentData(), Status.RESULT_SUCCESS)
        listener.throwOnSuccess = true
        val googlePay = createComponent()

        mountAndClick(googlePay)

        assertEquals(1, listener.results.size)
        assertFalse(ShadowLog.getLogs().any { it.msg.orEmpty().contains(TOKEN_SIGNATURE) })
    }

    @Test
    fun `click forwards the success without the token when onPaymentAuthorized is used`() {
        registry.result = ApiTaskResult(createPaymentData(), Status.RESULT_SUCCESS)
        val googlePay = createComponent(
            sheetCallbacks = GooglePayPaymentSheetCallbacks(
                onPaymentAuthorized = { _, completion -> completion.complete(GooglePayAuthorizationResult.success()) }
            )
        )

        mountAndClick(googlePay)

        assertNull(listener.results.single().encryptedPaymentData)
        assertEquals(1557L, listener.results.single().total.amount)
    }

    @Test
    fun `a non-SDK exception while reading the result reaches onPaymentError as SdkException`() {
        registry.result = ApiTaskResult(PaymentData.fromJson("[]"), Status.RESULT_SUCCESS)
        val googlePay = createComponent()

        mountAndClick(googlePay)

        assertIs<JSONException>(assertIs<SdkException>(listener.errors.single()).cause)
        assertTrue(listener.results.isEmpty())
    }

    @Test
    fun `the outcome reaches the first component after a second component of the same Activity is destroyed`() {
        registry.result = ApiTaskResult(createPaymentData(), Status.RESULT_SUCCESS)
        val googlePay = createComponent()
        val secondScreen = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        createComponent(eventListener = RecordingListener(), lifecycleOwner = secondScreen.get())

        secondScreen.destroy()
        mountAndClick(googlePay)

        assertEquals(TOKEN, listener.results.single().encryptedPaymentData)
        assertTrue(listener.errors.isEmpty())
    }

    @Test
    fun `the component of the recreated Activity takes over the open payment with its callbacks`() {
        val firstCallback = GooglePayPaymentAuthorizedCallback { _, _ -> }
        val recreatedCallback = GooglePayPaymentAuthorizedCallback { _, _ -> }
        val googlePay = createComponent(sheetCallbacks = GooglePayPaymentSheetCallbacks(firstCallback))
        mountAndClick(googlePay)
        val activePayment = GooglePayPaymentRegistry.getActivePayment()

        assertSame(firstCallback, activePayment?.callbacks?.onPaymentAuthorized)

        activityController.recreate()

        assertNull(activePayment?.callbacks)

        createComponent(sheetCallbacks = GooglePayPaymentSheetCallbacks(recreatedCallback))

        assertSame(recreatedCallback, activePayment?.callbacks?.onPaymentAuthorized)
    }

    @Test
    fun `a destroyed component without callbacks keeps the callbacks of the open payment`() {
        val callback = GooglePayPaymentAuthorizedCallback { _, _ -> }
        val secondScreen = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        createComponent(eventListener = RecordingListener(), lifecycleOwner = secondScreen.get())
        val googlePay = createComponent(sheetCallbacks = GooglePayPaymentSheetCallbacks(callback))
        mountAndClick(googlePay)

        secondScreen.destroy()

        assertSame(callback, GooglePayPaymentRegistry.getActivePayment()?.callbacks?.onPaymentAuthorized)
    }

    @Test
    fun `two components of the same Activity each receive the outcome of their own payment`() {
        registry.result = ApiTaskResult(createPaymentData(), Status.RESULT_SUCCESS)
        val secondContainer = FrameLayout(activityController.get())
        val secondListener = RecordingListener()
        val first = createComponent()
        val second = createComponent(eventListener = secondListener)

        first.mount(container, paymentContext)
        second.mount(secondContainer, paymentContext)
        idle()
        clickButton()

        assertEquals(1, listener.results.size)
        assertTrue(secondListener.results.isEmpty())

        clickButton(secondContainer)

        assertEquals(1, listener.results.size)
        assertEquals(1, secondListener.results.size)
        assertEquals(2, registry.launchCount)
    }

    private fun createComponent(
        resultRegistry: ActivityResultRegistry = registry,
        eventListener: GooglePayEventListener = listener,
        sheetCallbacks: GooglePayPaymentSheetCallbacks? = null,
        lifecycleOwner: ComponentActivity = activityController.get(),
    ): GooglePayComponent {
        return GooglePayComponent(
            owner = GooglePayComponentOwner(resultRegistry, lifecycleOwner, lifecycleOwner),
            config = config,
            listener = eventListener,
            callbacks = sheetCallbacks,
            serviceFactory = serviceFactory,
            serviceCallWrapper = ServiceCallWrapper(sessionScope, Dispatchers.Main),
            mainDispatcher = Dispatchers.Main,
        )
    }

    private fun mountAndClick(googlePay: GooglePayComponent) {
        googlePay.mount(container, paymentContext)
        idle()
        clickButton()
    }

    /**
     * The Google Pay button forwards its click listener to its inner view.
     */
    private fun clickButton(target: ViewGroup = container) {
        (target.getChildAt(0) as ViewGroup).getChildAt(0).performClick()
        idle()
    }

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun createActivePayment(callbacks: GooglePayPaymentSheetCallbacks?) = GooglePayActivePayment(
        paymentContext = paymentContext,
        config = config,
        callbackIntents = emptyList(),
        transactionState = GooglePayTransactionState(1557L, GooglePayTotalStatus.FINAL, emptyList()),
        callbacks = callbacks,
    )

    private fun createPaymentData(): PaymentData {
        return PaymentData.fromJson(
            "{\"apiVersion\":2,\"apiVersionMinor\":0,\"paymentMethodData\":{\"type\":\"CARD\"," +
                "\"tokenizationData\":{\"type\":\"PAYMENT_GATEWAY\",\"token\":${JSONObject.quote(TOKEN)}}}}"
        )
    }

    /**
     * Stands in for the Google Pay payment sheet: answers a launch with [result], or keeps it open when [result] is
     * not set.
     */
    private class TestActivityResultRegistry : ActivityResultRegistry() {
        var result: ApiTaskResult<PaymentData>? = null
        var launchCount = 0
        var lastRequestCode = 0

        override fun <I, O> onLaunch(
            requestCode: Int,
            contract: ActivityResultContract<I, O>,
            input: I,
            options: ActivityOptionsCompat?,
        ) {
            launchCount++
            lastRequestCode = requestCode
            result?.let { dispatchResult(requestCode, it) }
        }

        fun dispatchLastLaunch(result: ApiTaskResult<PaymentData>) {
            dispatchResult(lastRequestCode, result)
        }
    }

    private class RecordingListener : GooglePayEventListener {
        val results = mutableListOf<GooglePayPaymentResult>()
        val errors = mutableListOf<SdkException>()
        var cancelCount = 0
        var throwOnCancel = false
        var throwOnSuccess = false

        override fun onPaymentSuccess(result: GooglePayPaymentResult) {
            results.add(result)

            if (throwOnSuccess) {
                error("Listener error for ${result.encryptedPaymentData}")
            }
        }

        override fun onPaymentCancel() {
            cancelCount++

            if (throwOnCancel) {
                error("Listener error")
            }
        }

        override fun onPaymentError(exception: SdkException) {
            errors.add(exception)
        }
    }

    private companion object {
        private const val TOKEN_SIGNATURE = "MEUCIQDexampleSignature"
        private const val TOKEN = "{\"signature\":\"$TOKEN_SIGNATURE\",\"protocolVersion\":\"ECv2\"}"
        private val ALLOWED_PAYMENT_METHODS =
            GooglePayRequestBuilder.buildIsReadyToPayRequest(listOf("MASTERCARD", "VISA"))
                .getJSONArray("allowedPaymentMethods")
                .toString()
    }
}
