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
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.ActivityResultLauncher
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.savedstate.SavedStateRegistryOwner
import com.google.android.gms.tasks.Task
import com.google.android.gms.wallet.PaymentData
import com.google.android.gms.wallet.contract.ApiTaskResult
import com.google.android.gms.wallet.contract.TaskResultContracts
import com.onlinepayments.sdk.client.android.domain.AmountOfMoneyWithAmount
import com.onlinepayments.sdk.client.android.domain.Constants
import com.onlinepayments.sdk.client.android.domain.PaymentContextWithAmount
import com.onlinepayments.sdk.client.android.domain.exceptions.GooglePayException
import com.onlinepayments.sdk.client.android.domain.exceptions.SdkException
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayConfig
import com.onlinepayments.sdk.client.android.domain.paymentProduct.specificData.PaymentProduct320SpecificData
import com.onlinepayments.sdk.client.android.facade.OnlinePaymentsSdk
import com.onlinepayments.sdk.client.android.facade.helpers.ServiceCallWrapper
import com.onlinepayments.sdk.client.android.facade.listeners.GooglePayEventListener
import com.onlinepayments.sdk.client.android.facade.listeners.GooglePayPaymentSheetCallbacks
import com.onlinepayments.sdk.client.android.infrastructure.googlePay.GooglePayButtonFactory
import com.onlinepayments.sdk.client.android.infrastructure.googlePay.GooglePayEventMapper
import com.onlinepayments.sdk.client.android.infrastructure.googlePay.GooglePayPaymentRegistry
import com.onlinepayments.sdk.client.android.infrastructure.interfaces.IServiceFactory
import com.onlinepayments.sdk.client.android.infrastructure.providers.LoggerProvider
import com.onlinepayments.sdk.client.android.services.interfaces.IGooglePayService
import com.onlinepayments.sdk.client.android.services.interfaces.IPaymentProductService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.lang.ref.WeakReference
import kotlin.coroutines.resume

/**
 * Google Pay for one Activity or Fragment.
 *
 * Create one component for each Activity or Fragment with [OnlinePaymentsSdk.googlePay] and show the Google Pay button
 * with [mount]. The result is sent to the [GooglePayEventListener], also when the Activity is recreated while the
 * payment sheet is open.
 *
 * @see OnlinePaymentsSdk.googlePay
 * @see GooglePayEventListener
 */
class GooglePayComponent internal constructor(
    owner: GooglePayComponentOwner,
    config: GooglePayConfig,
    private val listener: GooglePayEventListener,
    callbacks: GooglePayPaymentSheetCallbacks?,
    serviceFactory: IServiceFactory,
    private val serviceCallWrapper: ServiceCallWrapper,
    mainDispatcher: CoroutineDispatcher,
) {
    private val logger = LoggerProvider.logger
    private val paymentProductService: IPaymentProductService = serviceFactory.paymentProductService
    private val googlePayService: IGooglePayService = serviceFactory.googlePayService
    private val config = config.copy()
    private val callbacks = callbacks?.copy()
    private val componentScope = CoroutineScope(SupervisorJob() + mainDispatcher)
    private val activityResultRegistry = owner.activityResultRegistry
    private val slot = GooglePayPaymentRegistry.acquireSlot(activityResultRegistry)
    private val resultKey = "$RESULT_KEY.$slot"
    private val savedStateKey = "$SAVED_STATE_KEY.$slot"
    private val launcher: ActivityResultLauncher<Task<PaymentData>>
    private var paymentInProgress = false
    private var ignoreOpenPayment = false
    private var restoredTotal: AmountOfMoneyWithAmount? = null
    private var mountJob: Job? = null
    private var launchJob: Job? = null
    private var buttonReference: WeakReference<View>? = null

    init {
        restoreTotal(owner.savedStateRegistryOwner)

        // After a configuration change the payment sheet is still open, and the new component takes it over
        GooglePayPaymentRegistry.getActivePayment()?.let { activePayment ->
            if (activePayment.callbacks == null) {
                activePayment.callbacks = this.callbacks
            }
        }

        // A result that waits for the recreated Activity arrives already in register
        launcher = registerLauncher()

        owner.lifecycleOwner.lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) {
                componentScope.cancel()

                launcher.unregister()
                GooglePayPaymentRegistry.releaseSlot(activityResultRegistry, slot)

                // The callbacks of a destroyed Activity or Fragment must not be called
                val ownCallbacks = this@GooglePayComponent.callbacks
                GooglePayPaymentRegistry.getActivePayment()?.let { activePayment ->
                    if (ownCallbacks != null && activePayment.callbacks === ownCallbacks) {
                        activePayment.callbacks = null
                    }
                }

                owner.lifecycle.removeObserver(this)
            }
        })
    }

    /**
     * Shows the Google Pay button in the container.
     *
     * The button is shown only when the customer can pay with Google Pay. A click opens the Google Pay payment sheet
     * and the result is sent to the [GooglePayEventListener]. When the button cannot be shown, the error is sent to
     * [GooglePayEventListener.onPaymentError]. Read [GooglePayException.reason] to tell the cases apart: NOT_AVAILABLE
     * when Google Pay is not available, TIMEOUT or AVAILABILITY_CHECK_FAILED when Google could not tell, or the reason
     * of Google, for example when Google Play services are missing. A ConfigurationException means that the
     * configuration or the payment context is not valid, and the error of the Client API request for payment product
     * 320, for example a CommunicationException, means that the payment product could not be loaded.
     *
     * Call it again with a new payment context when the amount changes: the button is replaced. Call it on the main
     * thread.
     *
     * @param container The view that shows the Google Pay button
     * @param paymentContext The payment context containing the amount the customer pays, currency, country code, and
     *                       recurrence
     *
     * @see unmount
     * @see GooglePayEventListener
     */
    fun mount(container: ViewGroup, paymentContext: PaymentContextWithAmount) {
        unmount()

        mountJob = componentScope.launch {
            try {
                val allowedPaymentMethods = serviceCallWrapper.wrap("googlePay.mount") {
                    googlePayService.getAllowedPaymentMethods(
                        getSpecificData(paymentContext),
                        paymentContext,
                        config,
                        callbacks
                    )
                }
                val button = GooglePayButtonFactory.createButton(
                    container.context,
                    allowedPaymentMethods,
                    config.button
                ) { launch(paymentContext) }

                container.addView(button)
                buttonReference = WeakReference(button)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                notifyError(toSdkException(exception))
            }
        }
    }

    /**
     * Removes the Google Pay button. The result of a payment that is open in the Google Pay payment sheet is not sent
     * to the [GooglePayEventListener] anymore.
     *
     * @see mount
     */
    fun unmount() {
        mountJob?.cancel()
        mountJob = null

        buttonReference?.get()?.let { button -> (button.parent as? ViewGroup)?.removeView(button) }
        buttonReference = null

        if (paymentInProgress) {
            launchJob?.cancel()
            ignoreOpenPayment = true
            GooglePayPaymentRegistry.endPayment(null)
        }
    }

    private fun launch(paymentContext: PaymentContextWithAmount) {
        if (paymentInProgress) {
            return
        }

        paymentInProgress = true
        ignoreOpenPayment = false

        launchJob = componentScope.launch {
            try {
                val task = serviceCallWrapper.wrap("googlePay.launch") {
                    googlePayService.loadPaymentData(getSpecificData(paymentContext), paymentContext, config, callbacks)
                }

                launcher.launch(awaitCompletion(task))
            } catch (exception: CancellationException) {
                paymentInProgress = false
                throw exception
            } catch (exception: Exception) {
                paymentInProgress = false
                GooglePayPaymentRegistry.endPayment(null)
                notifyError(toSdkException(exception))
            }
        }
    }

    private fun registerLauncher(): ActivityResultLauncher<Task<PaymentData>> {
        return activityResultRegistry.register(
            resultKey,
            TaskResultContracts.GetPaymentDataResult()
        ) { result -> componentScope.launch { onPaymentDataResult(result) } }
    }

    private fun toSdkException(exception: Exception): SdkException {
        return exception as? SdkException ?: SdkException(exception.message ?: "Unknown error", cause = exception)
    }

    /**
     * The Activity Result contract of Google Pay resolves only a completed task.
     */
    private suspend fun awaitCompletion(task: Task<PaymentData>): Task<PaymentData> {
        return suspendCancellableCoroutine { continuation ->
            task.addOnCompleteListener { completedTask -> continuation.resume(completedTask) }
        }
    }

    private suspend fun getSpecificData(paymentContext: PaymentContextWithAmount): PaymentProduct320SpecificData? {
        return paymentProductService.getPaymentProduct(
            Constants.PAYMENT_PRODUCT_ID_GOOGLEPAY,
            paymentContext,
            checkAvailability = false
        ).paymentProduct320SpecificData
    }

    private fun onPaymentDataResult(result: ApiTaskResult<PaymentData>) {
        paymentInProgress = false

        val activePayment = GooglePayPaymentRegistry.getActivePayment()
        val total = activePayment?.let {
            AmountOfMoneyWithAmount(it.transactionState.total, it.paymentContext.amountOfMoney.currencyCode)
        } ?: restoredTotal
        val paymentData = result.result

        GooglePayPaymentRegistry.endPayment(activePayment)
        restoredTotal = null

        if (ignoreOpenPayment) {
            ignoreOpenPayment = false
            return
        }

        when {
            GooglePayEventMapper.isCancellation(result.status) -> notifyListener { listener.onPaymentCancel() }
            result.status.isSuccess && paymentData != null -> {
                val resultTotal = total ?: AmountOfMoneyWithAmount(0L, "")
                val paymentResult = try {
                    GooglePayEventMapper.mapPaymentResult(paymentData.toJson(), resultTotal)
                } catch (exception: Exception) {
                    notifyError(toSdkException(exception))
                    return
                }
                // With onPaymentAuthorized the merchant already received the token there, so it is not sent again.
                val successResult = if (callbacks?.onPaymentAuthorized != null) {
                    paymentResult.copy(encryptedPaymentData = null)
                } else {
                    paymentResult
                }

                notifyListener { listener.onPaymentSuccess(successResult) }
            }
            else -> notifyError(GooglePayEventMapper.mapGooglePayError(result.status))
        }
    }

    private fun restoreTotal(savedStateRegistryOwner: SavedStateRegistryOwner) {
        val savedStateRegistry = savedStateRegistryOwner.savedStateRegistry

        try {
            savedStateRegistry.consumeRestoredStateForKey(savedStateKey)?.let { state ->
                val currencyCode = state.getString(SAVED_STATE_CURRENCY_CODE_KEY)

                if (state.containsKey(SAVED_STATE_TOTAL_KEY) && currencyCode != null) {
                    restoredTotal = AmountOfMoneyWithAmount(state.getLong(SAVED_STATE_TOTAL_KEY), currencyCode)
                }
            }

            savedStateRegistry.registerSavedStateProvider(savedStateKey) {
                Bundle().apply {
                    GooglePayPaymentRegistry.getActivePayment()?.let { activePayment ->
                        val currencyCode = activePayment.paymentContext.amountOfMoney.currencyCode

                        putLong(SAVED_STATE_TOTAL_KEY, activePayment.transactionState.total)
                        putString(SAVED_STATE_CURRENCY_CODE_KEY, currencyCode)
                    }
                }
            }
        } catch (exception: IllegalArgumentException) {
            logger.i(TAG, "The total of the open Google Pay payment is already saved: ${exception.message}")
        } catch (exception: IllegalStateException) {
            logger.i(TAG, "The total of the open Google Pay payment cannot be restored: ${exception.message}")
        }
    }

    private fun notifyError(exception: SdkException) {
        notifyListener { listener.onPaymentError(exception) }
    }

    private fun notifyListener(action: () -> Unit) {
        try {
            action()
        } catch (exception: Exception) {
            logger.e(TAG, "Exception in the Google Pay event listener: ${exception.javaClass.simpleName}")
        }
    }

    private companion object {
        private val TAG: String = GooglePayComponent::class.java.name
        private const val RESULT_KEY = "com.onlinepayments.sdk.client.android.googlePay.result"
        private const val SAVED_STATE_KEY = "com.onlinepayments.sdk.client.android.googlePay"
        private const val SAVED_STATE_TOTAL_KEY = "total"
        private const val SAVED_STATE_CURRENCY_CODE_KEY = "currencyCode"
    }
}
