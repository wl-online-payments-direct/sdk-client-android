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
import com.google.android.gms.tasks.Task
import com.google.android.gms.wallet.PaymentData
import com.onlinepayments.sdk.client.android.domain.Constants
import com.onlinepayments.sdk.client.android.domain.PaymentContextWithAmount
import com.onlinepayments.sdk.client.android.domain.exceptions.GooglePayException
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayConfig
import com.onlinepayments.sdk.client.android.domain.paymentProduct.specificData.PaymentProduct320SpecificData
import com.onlinepayments.sdk.client.android.facade.listeners.GooglePayPaymentSheetCallbacks
import com.onlinepayments.sdk.client.android.infrastructure.interfaces.ICacheManager
import com.onlinepayments.sdk.client.android.infrastructure.interfaces.IGooglePayClient
import com.onlinepayments.sdk.client.android.infrastructure.providers.LoggerProvider
import com.onlinepayments.sdk.client.android.services.interfaces.IGooglePayService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

internal class GooglePayService(
    private val googlePayClient: IGooglePayClient,
    private val cacheManager: ICacheManager,
) : IGooglePayService {
    private val logger = LoggerProvider.logger

    /**
     * Asks Google whether the customer can pay with Google Pay on this device. Payment product 320 without networks
     * or gateway is not available. Only the answer of Google is cached: a timeout or an error is checked again on the
     * next call. A timeout or an error of Google is thrown as a GooglePayException with its own reason.
     */
    override suspend fun isReadyToPay(specificData: PaymentProduct320SpecificData?): Boolean {
        val networks = specificData?.networks.orEmpty().filterNotNull()

        if (networks.isEmpty() || specificData?.gateway.isNullOrBlank()) {
            return false
        }

        return checkIsReadyToPay(
            cacheKey = "isReadyToPay-${networks.joinToString(",")}",
            request = GooglePayRequestBuilder.buildIsReadyToPayRequest(networks),
        )
    }

    /**
     * Checks whether the customer can pay with the Google Pay configuration. Without card or billing address
     * restrictions the cached answer of [isReadyToPay] is used; with them Google is asked again with the full request.
     * A timeout or an error of Google is thrown as a GooglePayException with its own reason, so that "not available"
     * can be told apart from "the check failed".
     */
    override suspend fun isReady(
        specificData: PaymentProduct320SpecificData?,
        paymentContext: PaymentContextWithAmount,
        config: GooglePayConfig,
        callbacks: GooglePayPaymentSheetCallbacks?,
    ): Boolean {
        if (specificData == null || !isReadyToPay(specificData)) {
            return false
        }

        val requests = GooglePayRequestBuilder.buildGooglePayRequests(specificData, paymentContext, config, callbacks)

        if (config.cards == null && config.billingAddress == null) {
            return true
        }

        return checkIsReadyToPay(
            cacheKey = "isReadyToPay-${requests.isReadyToPayRequest}",
            request = requests.isReadyToPayRequest,
        )
    }

    override suspend fun getAllowedPaymentMethods(
        specificData: PaymentProduct320SpecificData?,
        paymentContext: PaymentContextWithAmount,
        config: GooglePayConfig,
        callbacks: GooglePayPaymentSheetCallbacks?,
    ): String {
        if (!isReady(specificData, paymentContext, config, callbacks)) {
            throw createNotAvailableException()
        }

        return GooglePayRequestBuilder.buildGooglePayRequests(
            getAvailableSpecificData(specificData),
            paymentContext,
            config,
            callbacks,
        ).allowedPaymentMethods.toString()
    }

    override suspend fun loadPaymentData(
        specificData: PaymentProduct320SpecificData?,
        paymentContext: PaymentContextWithAmount,
        config: GooglePayConfig,
        callbacks: GooglePayPaymentSheetCallbacks?,
    ): Task<PaymentData> {
        if (!isReady(specificData, paymentContext, config, callbacks)) {
            throw createNotAvailableException()
        }

        val requests = GooglePayRequestBuilder.buildGooglePayRequests(
            getAvailableSpecificData(specificData),
            paymentContext,
            config,
            callbacks,
        )
        val callbackIntents = requests.paymentDataRequest.optJSONArray("callbackIntents")
        val activePayment = GooglePayActivePayment(
            paymentContext = paymentContext,
            config = config,
            callbackIntents = List(callbackIntents?.length() ?: 0) { index -> callbackIntents!!.getString(index) },
            transactionState = GooglePayRequestBuilder.createInitialTransactionState(paymentContext, config),
            callbacks = callbacks,
        )

        GooglePayPaymentRegistry.startPayment(activePayment)

        return googlePayClient.loadPaymentData(requests.paymentDataRequest)
    }

    private fun getAvailableSpecificData(specificData: PaymentProduct320SpecificData?): PaymentProduct320SpecificData {
        return specificData ?: throw createNotAvailableException()
    }

    private fun createNotAvailableException(): GooglePayException {
        return GooglePayException(
            NOT_AVAILABLE_MESSAGE,
            mapOf(GooglePayException.REASON_KEY to GooglePayException.REASON_NOT_AVAILABLE)
        )
    }

    private suspend fun checkIsReadyToPay(cacheKey: String, request: JSONObject): Boolean {
        return try {
            cacheManager.getOrFetch(cacheKey) {
                withTimeout(Constants.ACCEPTABLE_WAIT_TIME_IN_MILLISECONDS.toLong()) {
                    googlePayClient.isReadyToPay(request)
                }
            }
        } catch (exception: TimeoutCancellationException) {
            logger.e(TAG, "Timeout while making isReadyToPay call")

            throw GooglePayException(
                "Google Pay did not answer in time.",
                mapOf(GooglePayException.REASON_KEY to GooglePayException.REASON_TIMEOUT),
                exception
            )
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            logger.e(TAG, "Exception occurred while making isReadyToPay call: ${exception.message}")

            throw mapAvailabilityException(exception)
        }
    }

    /**
     * An error of Google Pay, for example when Google Play services are missing or out of date, keeps its status code
     * and reason; any other error gets the reason AVAILABILITY_CHECK_FAILED.
     */
    private fun mapAvailabilityException(exception: Exception): GooglePayException {
        if (exception is ApiException) {
            val mapped = GooglePayEventMapper.mapGooglePayError(exception.status)

            return GooglePayException(mapped.message ?: NOT_AVAILABLE_MESSAGE, mapped.metadata, exception)
        }

        return GooglePayException(
            exception.message ?: "The Google Pay availability check failed.",
            mapOf(GooglePayException.REASON_KEY to GooglePayException.REASON_AVAILABILITY_CHECK_FAILED),
            exception
        )
    }

    private companion object {
        private val TAG: String = GooglePayService::class.java.name
        private const val NOT_AVAILABLE_MESSAGE = "Google Pay is not available for this session."
    }
}
