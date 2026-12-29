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

import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Status
import com.google.android.gms.wallet.WalletConstants
import com.onlinepayments.sdk.client.android.domain.AmountOfMoneyWithAmount
import com.onlinepayments.sdk.client.android.domain.exceptions.ConfigurationException
import com.onlinepayments.sdk.client.android.domain.exceptions.GooglePayException
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayAddress
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayAuthorizationResult
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayCallbackTrigger
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayCardFundingSource
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayCardInfo
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayPartialAddress
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayPaymentDataChange
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayPaymentDataUpdate
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayPaymentResult
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePaySheetErrorReason
import org.json.JSONObject

/**
 * Maps the Google Pay objects to the SDK models and the answers of the merchant to the Google Pay objects.
 */
internal object GooglePayEventMapper {
    private const val DEFAULT_SHEET_ERROR_MESSAGE ="The payment could not be completed. Please try again."
    private const val DEFAULT_ERROR_MESSAGE = "Google Pay could not complete the payment."

    private const val INTENT_PAYMENT_AUTHORIZATION = "PAYMENT_AUTHORIZATION"
    private const val INTENT_SHIPPING_ADDRESS = "SHIPPING_ADDRESS"
    private const val INTENT_SHIPPING_OPTION = "SHIPPING_OPTION"
    private const val INTENT_PAYMENT_METHOD = "PAYMENT_METHOD"

    private val WALLET_STATUS_CODE_NAMES = mapOf(
        WalletConstants.ERROR_CODE_SERVICE_UNAVAILABLE to "SERVICE_UNAVAILABLE",
        WalletConstants.ERROR_CODE_INVALID_PARAMETERS to "INVALID_PARAMETERS",
        WalletConstants.ERROR_CODE_MERCHANT_ACCOUNT_ERROR to "MERCHANT_ACCOUNT_ERROR",
        WalletConstants.ERROR_CODE_BUYER_ACCOUNT_ERROR to "BUYER_ACCOUNT_ERROR",
        WalletConstants.ERROR_CODE_INVALID_TRANSACTION to "INVALID_TRANSACTION",
        WalletConstants.ERROR_CODE_AUTHENTICATION_FAILURE to "AUTHENTICATION_FAILURE",
        WalletConstants.ERROR_CODE_UNSUPPORTED_API_VERSION to "UNSUPPORTED_API_VERSION",
        WalletConstants.ERROR_CODE_UNKNOWN to "UNKNOWN",
        WalletConstants.ERROR_CODE_ILLEGAL_CALLER to "ILLEGAL_CALLER",
        WalletConstants.ERROR_CODE_APP_LABEL_UNAVAILABLE to "APP_LABEL_UNAVAILABLE",
    )

    fun isCancellation(status: Status): Boolean =
        status.statusCode == CommonStatusCodes.CANCELED ||
            status.statusCode == WalletConstants.ERROR_CODE_USER_CANCELLED

    fun mapGooglePayError(status: Status): GooglePayException {
        val reason = WALLET_STATUS_CODE_NAMES[status.statusCode]
            ?: CommonStatusCodes.getStatusCodeString(status.statusCode)
                .takeUnless { it.startsWith("unknown", ignoreCase = true) }
        val metadata = buildMap<String, Any?> {
            reason?.let { put(GooglePayException.REASON_KEY, it) }
            put("statusCode", status.statusCode)
        }

        return GooglePayException(status.statusMessage?.takeIf { it.isNotEmpty() } ?: DEFAULT_ERROR_MESSAGE, metadata)
    }

    fun mapPaymentResult(paymentData: String, total: AmountOfMoneyWithAmount): GooglePayPaymentResult {
        val json = JSONObject(paymentData)
        val paymentMethodData = json.optJSONObject("paymentMethodData")
        val token = paymentMethodData?.optJSONObject("tokenizationData")?.optStringOrNull("token")
            ?: throw GooglePayException(DEFAULT_ERROR_MESSAGE)

        return GooglePayPaymentResult(
            encryptedPaymentData = token,
            cardDescription = paymentMethodData.optStringOrNull("description"),
            total = total,
            email = json.optStringOrNull("email"),
            shippingAddress = json.optJSONObject("shippingAddress")?.let(::mapAddress),
            billingAddress = paymentMethodData.optJSONObject("info")
                ?.optJSONObject("billingAddress")
                ?.let(::mapAddress),
            shippingOptionId = json.optJSONObject("shippingOptionData")?.optStringOrNull("id"),
        )
    }

    fun mapPaymentDataChange(intermediatePaymentData: String): GooglePayPaymentDataChange {
        val json = JSONObject(intermediatePaymentData)
        val cardInfo = json.optJSONObject("paymentMethodData")?.optJSONObject("info")

        return GooglePayPaymentDataChange(
            callbackTrigger = mapCallbackTrigger(json.optString("callbackTrigger")),
            shippingAddress = json.optJSONObject("shippingAddress")?.let(::mapPartialAddress),
            shippingOptionId = json.optJSONObject("shippingOptionData")?.optStringOrNull("id"),
            card = cardInfo?.let {
                GooglePayCardInfo(
                    network = it.optStringOrNull("cardNetwork"),
                    fundingSource = mapCardFundingSource(it.optString("cardFundingSource")),
                    billingAddress = it.optJSONObject("billingAddress")?.let(::mapPartialAddress),
                )
            },
        )
    }

    /**
     * Applies the answer of the merchant to the transaction state of the active payment and returns the
     * PaymentDataRequestUpdate JSON. Values that are not set stay unchanged.
     *
     * @throws ConfigurationException when the answer is not valid
     */
    fun mapPaymentDataUpdate(
        activePayment: GooglePayActivePayment,
        change: GooglePayPaymentDataChange,
        update: GooglePayPaymentDataUpdate,
    ): String {
        val currentState = activePayment.transactionState
        val total = update.total ?: currentState.total

        if (total < 0) {
            throw ConfigurationException("The GooglePayPaymentDataUpdate parameter 'total' cannot be negative.")
        }

        val newState = GooglePayTransactionState(
            total = total,
            totalStatus = update.totalStatus ?: currentState.totalStatus,
            displayItems = update.displayItems ?: currentState.displayItems,
        )

        GooglePayRequestBuilder.validateTotalStatus(activePayment.config.checkoutOption, newState.totalStatus)

        val result = JSONObject().put(
            "newTransactionInfo",
            GooglePayRequestBuilder.buildTransactionInfo(activePayment.paymentContext, activePayment.config, newState),
        )

        update.shippingOptions?.takeIf { it.isNotEmpty() }?.let { options ->
            val selectedOptionId = change.shippingOptionId?.takeIf { id -> options.any { it.id == id } }
                ?: options.first().id

            result.put(
                "newShippingOptionParameters",
                GooglePayRequestBuilder.buildShippingOptionParameters(options, selectedOptionId),
            )
        }

        update.error?.let { error ->
            result.put("error", createError(error.reason, error.message, activePayment, change.callbackTrigger))
        }

        activePayment.transactionState = newState

        return result.toString()
    }

    fun mapAuthorizationResult(result: GooglePayAuthorizationResult, activePayment: GooglePayActivePayment): String {
        if (result.success) {
            return JSONObject().put("transactionState", "SUCCESS").toString()
        }

        val reason = result.reason ?: GooglePaySheetErrorReason.OTHER_ERROR
        val intent = getIntent(reason)?.takeIf { it in activePayment.callbackIntents } ?: INTENT_PAYMENT_AUTHORIZATION

        return createAuthorizationError(
            result.message?.takeIf { it.isNotEmpty() } ?: DEFAULT_SHEET_ERROR_MESSAGE,
            reason,
            intent,
        )
    }

    fun createDefaultPaymentDataUpdate(
        activePayment: GooglePayActivePayment?,
        callbackTrigger: GooglePayCallbackTrigger,
    ): String {
        val error = createError(
            GooglePaySheetErrorReason.OTHER_ERROR,
            DEFAULT_SHEET_ERROR_MESSAGE,
            activePayment,
            callbackTrigger,
        )

        return JSONObject().put("error", error).toString()
    }

    fun createDefaultAuthorizationResult(): String {
        return createAuthorizationError(
            DEFAULT_SHEET_ERROR_MESSAGE,
            GooglePaySheetErrorReason.OTHER_ERROR,
            INTENT_PAYMENT_AUTHORIZATION
        )
    }

    private fun createAuthorizationError(message: String, reason: GooglePaySheetErrorReason, intent: String): String {
        return JSONObject()
            .put("transactionState", "ERROR")
            .put(
                "error",
                JSONObject()
                    .put("reason", mapSheetErrorReason(reason))
                    .put("message", message)
                    .put("intent", intent)
            )
            .toString()
    }

    private fun createError(
        reason: GooglePaySheetErrorReason,
        message: String,
        activePayment: GooglePayActivePayment?,
        callbackTrigger: GooglePayCallbackTrigger,
    ): JSONObject {
        val registeredIntents = activePayment?.callbackIntents.orEmpty()
        val currentIntent = getCurrentIntent(callbackTrigger, registeredIntents)
        val intent = getIntent(reason)?.takeIf { it in registeredIntents } ?: currentIntent

        return JSONObject()
            .put("reason", mapSheetErrorReason(reason))
            .put("message", message)
            .put("intent", intent)
    }

    private fun getIntent(reason: GooglePaySheetErrorReason): String? {
        return when (reason) {
            GooglePaySheetErrorReason.SHIPPING_ADDRESS_INVALID,
            GooglePaySheetErrorReason.SHIPPING_ADDRESS_UNSERVICEABLE -> INTENT_SHIPPING_ADDRESS
            GooglePaySheetErrorReason.SHIPPING_OPTION_INVALID -> INTENT_SHIPPING_OPTION
            GooglePaySheetErrorReason.PAYMENT_DATA_INVALID -> INTENT_PAYMENT_AUTHORIZATION
            GooglePaySheetErrorReason.OTHER_ERROR -> null
        }
    }

    private fun getCurrentIntent(callbackTrigger: GooglePayCallbackTrigger, registeredIntents: List<String>): String {
        val intent = when (callbackTrigger) {
            GooglePayCallbackTrigger.SHIPPING_ADDRESS -> INTENT_SHIPPING_ADDRESS
            GooglePayCallbackTrigger.SHIPPING_OPTION -> INTENT_SHIPPING_OPTION
            GooglePayCallbackTrigger.PAYMENT_METHOD -> INTENT_PAYMENT_METHOD
            GooglePayCallbackTrigger.INITIALIZE -> null
        }

        return intent?.takeIf { it in registeredIntents }
            ?: registeredIntents.firstOrNull { it != INTENT_PAYMENT_AUTHORIZATION }
            ?: INTENT_PAYMENT_AUTHORIZATION
    }

    private fun mapSheetErrorReason(reason: GooglePaySheetErrorReason): String {
        return when (reason) {
            GooglePaySheetErrorReason.SHIPPING_ADDRESS_INVALID -> "SHIPPING_ADDRESS_INVALID"
            GooglePaySheetErrorReason.SHIPPING_ADDRESS_UNSERVICEABLE -> "SHIPPING_ADDRESS_UNSERVICEABLE"
            GooglePaySheetErrorReason.SHIPPING_OPTION_INVALID -> "SHIPPING_OPTION_INVALID"
            GooglePaySheetErrorReason.PAYMENT_DATA_INVALID -> "PAYMENT_DATA_INVALID"
            GooglePaySheetErrorReason.OTHER_ERROR -> "OTHER_ERROR"
        }
    }

    private fun mapCallbackTrigger(callbackTrigger: String): GooglePayCallbackTrigger {
        return when (callbackTrigger) {
            "SHIPPING_ADDRESS" -> GooglePayCallbackTrigger.SHIPPING_ADDRESS
            "SHIPPING_OPTION" -> GooglePayCallbackTrigger.SHIPPING_OPTION
            "PAYMENT_METHOD" -> GooglePayCallbackTrigger.PAYMENT_METHOD
            else -> GooglePayCallbackTrigger.INITIALIZE
        }
    }

    private fun mapCardFundingSource(cardFundingSource: String): GooglePayCardFundingSource {
        return when (cardFundingSource) {
            "CREDIT" -> GooglePayCardFundingSource.CREDIT
            "DEBIT" -> GooglePayCardFundingSource.DEBIT
            "PREPAID" -> GooglePayCardFundingSource.PREPAID
            else -> GooglePayCardFundingSource.UNKNOWN
        }
    }

    private fun mapAddress(address: JSONObject): GooglePayAddress {
        return GooglePayAddress(
            name = address.optStringOrNull("name"),
            address1 = address.optStringOrNull("address1"),
            address2 = address.optStringOrNull("address2"),
            address3 = address.optStringOrNull("address3"),
            locality = address.optStringOrNull("locality"),
            administrativeArea = address.optStringOrNull("administrativeArea"),
            postalCode = address.optStringOrNull("postalCode"),
            countryCode = address.optStringOrNull("countryCode"),
            phoneNumber = address.optStringOrNull("phoneNumber"),
        )
    }

    private fun mapPartialAddress(address: JSONObject): GooglePayPartialAddress {
        return GooglePayPartialAddress(
            locality = address.optStringOrNull("locality"),
            administrativeArea = address.optStringOrNull("administrativeArea"),
            postalCode = address.optStringOrNull("postalCode"),
            countryCode = address.optStringOrNull("countryCode"),
        )
    }

    private fun JSONObject.optStringOrNull(name: String): String? {
        return if (isNull(name)) null else optString(name).takeIf { it.isNotEmpty() }
    }
}
