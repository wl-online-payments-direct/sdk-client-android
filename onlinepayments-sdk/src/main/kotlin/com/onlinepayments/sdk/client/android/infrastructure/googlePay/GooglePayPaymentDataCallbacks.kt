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
import com.google.android.gms.wallet.callback.BasePaymentDataCallbacks
import com.google.android.gms.wallet.callback.IntermediatePaymentData
import com.google.android.gms.wallet.callback.OnCompleteListener
import com.google.android.gms.wallet.callback.PaymentAuthorizationResult
import com.google.android.gms.wallet.callback.PaymentDataRequestUpdate
import com.onlinepayments.sdk.client.android.domain.AmountOfMoneyWithAmount
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayCallbackTrigger
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayPaymentDataChange
import com.onlinepayments.sdk.client.android.facade.OnlinePaymentsSdk
import com.onlinepayments.sdk.client.android.infrastructure.providers.LoggerProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Forwards the payment sheet callbacks of Google Pay to the merchant callbacks of the open payment. Without an open
 * payment or without merchant callbacks, or when a merchant callback fails, the payment sheet shows a general error.
 */
internal class GooglePayPaymentDataCallbacks : BasePaymentDataCallbacks() {
    private val logger = LoggerProvider.logger
    private val scope = CoroutineScope(SupervisorJob() + OnlinePaymentsSdk.mainDispatcher)

    override fun onPaymentDataChanged(
        intermediatePaymentData: IntermediatePaymentData?,
        onCompleteListener: OnCompleteListener<PaymentDataRequestUpdate>,
    ) {
        scope.launch {
            val activePayment = GooglePayPaymentRegistry.getActivePayment()
            val change = mapPaymentDataChange(intermediatePaymentData)
            val callback = activePayment?.let { GooglePayPaymentRegistry.awaitCallbacks(it)?.onPaymentDataChanged }
            val isCompleted = AtomicBoolean(false)

            fun complete(update: String) {
                if (isCompleted.compareAndSet(false, true)) {
                    onCompleteListener.complete(PaymentDataRequestUpdate.fromJson(update))
                }
            }

            if (activePayment == null || change == null || callback == null) {
                complete(GooglePayEventMapper.createDefaultPaymentDataUpdate(activePayment, getCallbackTrigger(change)))
                return@launch
            }

            try {
                callback.onPaymentDataChanged(change) { update ->
                    scope.launch {
                        val result = try {
                            GooglePayEventMapper.mapPaymentDataUpdate(activePayment, change, update)
                        } catch (exception: Exception) {
                            logger.e(TAG, "The payment data update answer is not valid: ${exception.message}")
                            GooglePayEventMapper.createDefaultPaymentDataUpdate(activePayment, change.callbackTrigger)
                        }

                        complete(result)
                    }
                }
            } catch (exception: Exception) {
                logger.e(TAG, "The payment data update callback failed: ${exception.javaClass.simpleName}")
                complete(GooglePayEventMapper.createDefaultPaymentDataUpdate(activePayment, change.callbackTrigger))
            }
        }
    }

    override fun onPaymentAuthorized(
        paymentData: PaymentData?,
        onCompleteListener: OnCompleteListener<PaymentAuthorizationResult>,
    ) {
        scope.launch {
            val activePayment = GooglePayPaymentRegistry.getActivePayment()
            val callback = activePayment?.let { GooglePayPaymentRegistry.awaitCallbacks(it)?.onPaymentAuthorized }
            val isCompleted = AtomicBoolean(false)

            fun complete(result: String) {
                if (isCompleted.compareAndSet(false, true)) {
                    onCompleteListener.complete(PaymentAuthorizationResult.fromJson(result))
                }
            }

            if (activePayment == null || paymentData == null || callback == null) {
                complete(GooglePayEventMapper.createDefaultAuthorizationResult())
                return@launch
            }

            try {
                val payment = GooglePayEventMapper.mapPaymentResult(
                    paymentData.toJson(),
                    AmountOfMoneyWithAmount(
                        activePayment.transactionState.total,
                        activePayment.paymentContext.amountOfMoney.currencyCode,
                    ),
                )

                callback.onPaymentAuthorized(payment) { result ->
                    scope.launch {
                        val answer = try {
                            GooglePayEventMapper.mapAuthorizationResult(result, activePayment)
                        } catch (exception: Exception) {
                            logger.e(TAG, "The payment authorization answer is not valid: ${exception.message}")
                            GooglePayEventMapper.createDefaultAuthorizationResult()
                        }

                        complete(answer)
                    }
                }
            } catch (exception: Exception) {
                logger.e(TAG, "The payment authorization callback failed: ${exception.javaClass.simpleName}")
                complete(GooglePayEventMapper.createDefaultAuthorizationResult())
            }
        }
    }

    private fun mapPaymentDataChange(intermediatePaymentData: IntermediatePaymentData?): GooglePayPaymentDataChange? {
        if (intermediatePaymentData == null) {
            return null
        }

        return try {
            GooglePayEventMapper.mapPaymentDataChange(intermediatePaymentData.toJson())
        } catch (exception: Exception) {
            logger.e(TAG, "The payment data change of Google Pay could not be read: ${exception.javaClass.simpleName}")
            null
        }
    }

    private fun getCallbackTrigger(change: GooglePayPaymentDataChange?): GooglePayCallbackTrigger {
        return change?.callbackTrigger ?: GooglePayCallbackTrigger.INITIALIZE
    }

    private companion object {
        private val TAG: String = GooglePayPaymentDataCallbacks::class.java.name
    }
}
