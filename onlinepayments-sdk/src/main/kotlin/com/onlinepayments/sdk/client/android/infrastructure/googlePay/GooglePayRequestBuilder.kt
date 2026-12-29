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

import com.onlinepayments.sdk.client.android.domain.Constants
import com.onlinepayments.sdk.client.android.domain.PaymentContextWithAmount
import com.onlinepayments.sdk.client.android.domain.exceptions.ConfigurationException
import com.onlinepayments.sdk.client.android.domain.exceptions.InvalidArgumentException
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayAddressFormat
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayBillingAddressConfig
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayCardOptions
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayCheckoutOption
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayConfig
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayDisplayItem
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayDisplayItemStatus
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayDisplayItemType
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayShippingConfig
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayShippingOption
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayTotalStatus
import com.onlinepayments.sdk.client.android.domain.paymentProduct.specificData.PaymentProduct320SpecificData
import com.onlinepayments.sdk.client.android.facade.listeners.GooglePayPaymentSheetCallbacks
import com.onlinepayments.sdk.client.android.infrastructure.utils.AmountFormatter
import org.json.JSONArray
import org.json.JSONObject

/**
 * Builds the Google Pay API requests from the payment product 320 data, the payment context and the Google Pay
 * configuration, and validates the configuration.
 */
internal object GooglePayRequestBuilder {
    private const val API_VERSION_MINOR = 0
    private const val PAYMENT_METHOD_TYPE = "CARD"
    private const val TOKENIZATION_TYPE = "PAYMENT_GATEWAY"
    private const val CONFIG_NAME = "GooglePayConfig"
    private const val MAX_FRACTION_DIGITS = 2
    private val allowedAuthMethods = listOf("PAN_ONLY", "CRYPTOGRAM_3DS")
    private val countryCodePattern = Regex("^[A-Z]{2}$")

    /**
     * Builds the minimal IsReadyToPayRequest that is used to filter the payment product list.
     */
    fun buildIsReadyToPayRequest(networks: List<String>): JSONObject {
        return createBaseRequest()
            .put("allowedPaymentMethods", createAllowedPaymentMethods(networks, null))
    }

    /**
     * Validates the configuration and the payment context, and builds the requests of a Google Pay payment.
     *
     * @param specificData the payment product 320 data with the gateway and the card networks
     * @param paymentContext the payment context with the amount, the currency and the country
     * @param config the Google Pay configuration of the merchant
     * @param callbacks the payment sheet callbacks the merchant implements
     *
     * @return the IsReadyToPayRequest, the PaymentDataRequest and the allowed payment methods for the button
     */
    fun buildGooglePayRequests(
        specificData: PaymentProduct320SpecificData,
        paymentContext: PaymentContextWithAmount,
        config: GooglePayConfig,
        callbacks: GooglePayPaymentSheetCallbacks? = null,
    ): GooglePayRequests {
        validateCurrencyCode(paymentContext.amountOfMoney.currencyCode)
        validateConfig(config, callbacks)

        val gateway = specificData.gateway.orEmpty()
        val networks = specificData.networks.orEmpty().filterNotNull()

        return GooglePayRequests(
            isReadyToPayRequest = createBaseRequest()
                .put("allowedPaymentMethods", createAllowedPaymentMethods(networks, config)),
            paymentDataRequest = buildPaymentDataRequest(networks, gateway, paymentContext, config, callbacks),
            allowedPaymentMethods = createAllowedPaymentMethods(networks, config),
        )
    }

    /**
     * Builds the transaction info for the PaymentDataRequest and for the transaction info update of the payment sheet
     * callbacks.
     */
    fun buildTransactionInfo(
        paymentContext: PaymentContextWithAmount,
        config: GooglePayConfig,
        state: GooglePayTransactionState,
    ): JSONObject {
        val currencyCode = paymentContext.amountOfMoney.currencyCode
        val transactionInfo = JSONObject()
            .put("totalPriceStatus", mapTotalStatus(state.totalStatus))
            .put("totalPrice", AmountFormatter.formatAmountInMajorUnits(state.total, currencyCode))
            .put("currencyCode", currencyCode)
            .put("countryCode", getCountryCode(paymentContext, config))

        config.checkoutOption?.let { transactionInfo.put("checkoutOption", mapCheckoutOption(it)) }

        if (state.displayItems.isNotEmpty()) {
            transactionInfo.put("displayItems", createDisplayItems(state.displayItems, currencyCode))
        }

        config.totalLabel?.takeIf { it.isNotEmpty() }?.let { transactionInfo.put("totalPriceLabel", it) }

        return transactionInfo
    }

    fun createInitialTransactionState(
        paymentContext: PaymentContextWithAmount,
        config: GooglePayConfig,
    ): GooglePayTransactionState {
        val total = paymentContext.amountOfMoney.amount
            ?: throw InvalidArgumentException("The PaymentContext parameter 'amountOfMoney.amount' is mandatory.")

        return GooglePayTransactionState(
            total = total,
            totalStatus = config.totalStatus ?: GooglePayTotalStatus.FINAL,
            displayItems = config.displayItems.orEmpty(),
        )
    }

    fun buildShippingOptionParameters(
        options: List<GooglePayShippingOption>,
        defaultSelectedOptionId: String?,
    ): JSONObject {
        val shippingOptions = JSONArray()

        options.forEach { option ->
            val shippingOption = JSONObject()
                .put("id", option.id)
                .put("label", option.label)

            option.description?.takeIf { it.isNotEmpty() }?.let { shippingOption.put("description", it) }
            shippingOptions.put(shippingOption)
        }

        val parameters = JSONObject().put("shippingOptions", shippingOptions)
        defaultSelectedOptionId?.takeIf { it.isNotEmpty() }?.let { parameters.put("defaultSelectedOptionId", it) }

        return parameters
    }

    fun validateTotalStatus(checkoutOption: GooglePayCheckoutOption?, totalStatus: GooglePayTotalStatus?) {
        if (
            checkoutOption == GooglePayCheckoutOption.COMPLETE_IMMEDIATE_PURCHASE &&
            totalStatus == GooglePayTotalStatus.ESTIMATED
        ) {
            throw ConfigurationException(
                "The $CONFIG_NAME parameter 'checkoutOption' COMPLETE_IMMEDIATE_PURCHASE cannot be used with " +
                    "'totalStatus' ESTIMATED."
            )
        }
    }

    private fun buildPaymentDataRequest(
        networks: List<String>,
        gateway: String,
        paymentContext: PaymentContextWithAmount,
        config: GooglePayConfig,
        callbacks: GooglePayPaymentSheetCallbacks?,
    ): JSONObject {
        val tokenizationSpecification = JSONObject()
            .put("type", TOKENIZATION_TYPE)
            .put(
                "parameters",
                JSONObject()
                    .put("gateway", gateway)
                    .put("gatewayMerchantId", config.pspid)
            )
        val cardPaymentMethod = createCardPaymentMethod(createCardParameters(networks, config))
            .put("tokenizationSpecification", tokenizationSpecification)
        val request = createBaseRequest()
            .put("merchantInfo", JSONObject().put("merchantName", config.merchantName))
            .put("allowedPaymentMethods", JSONArray().put(cardPaymentMethod))
            .put(
                "transactionInfo",
                buildTransactionInfo(paymentContext, config, createInitialTransactionState(paymentContext, config))
            )
        val callbackIntents = createCallbackIntents(config, callbacks)

        if (callbackIntents.isNotEmpty()) {
            request.put("callbackIntents", JSONArray(callbackIntents))
        }

        if (config.emailRequired == true) {
            request.put("emailRequired", true)
        }

        config.shipping?.let { addShipping(request, it) }

        return request
    }

    private fun createBaseRequest(): JSONObject {
        return JSONObject()
            .put("apiVersion", Constants.GOOGLE_API_VERSION)
            .put("apiVersionMinor", API_VERSION_MINOR)
    }

    private fun createAllowedPaymentMethods(networks: List<String>, config: GooglePayConfig?): JSONArray {
        return JSONArray().put(createCardPaymentMethod(createCardParameters(networks, config)))
    }

    private fun createCardPaymentMethod(cardParameters: JSONObject): JSONObject {
        return JSONObject()
            .put("type", PAYMENT_METHOD_TYPE)
            .put("parameters", cardParameters)
    }

    private fun createCardParameters(networks: List<String>, config: GooglePayConfig?): JSONObject {
        val cardParameters = JSONObject()
            .put("allowedAuthMethods", JSONArray(allowedAuthMethods))
            .put("allowedCardNetworks", JSONArray(networks))

        config?.cards?.let { addCardOptions(cardParameters, it) }
        config?.billingAddress?.let { addBillingAddress(cardParameters, it) }

        return cardParameters
    }

    private fun addCardOptions(cardParameters: JSONObject, cards: GooglePayCardOptions) {
        cards.allowsCredit?.let { cardParameters.put("allowCreditCards", it) }
        cards.allowsPrepaid?.let { cardParameters.put("allowPrepaidCards", it) }

        cards.allowedIssuerCountryCodes?.takeIf { it.isNotEmpty() }?.let {
            cardParameters.put("allowedIssuerCountryCodes", JSONArray(it))
        }
        cards.blockedIssuerCountryCodes?.takeIf { it.isNotEmpty() }?.let {
            cardParameters.put("blockedIssuerCountryCodes", JSONArray(it))
        }
    }

    private fun addBillingAddress(cardParameters: JSONObject, billingAddress: GooglePayBillingAddressConfig) {
        val billingAddressParameters = JSONObject()

        billingAddress.format?.let { billingAddressParameters.put("format", mapAddressFormat(it)) }
        billingAddress.phoneNumberRequired?.let { billingAddressParameters.put("phoneNumberRequired", it) }

        cardParameters
            .put("billingAddressRequired", true)
            .put("billingAddressParameters", billingAddressParameters)
    }

    private fun addShipping(request: JSONObject, shipping: GooglePayShippingConfig) {
        request.put("shippingAddressRequired", true)

        val allowedCountryCodes = shipping.allowedCountryCodes
        val phoneNumberRequired = shipping.phoneNumberRequired

        if (!allowedCountryCodes.isNullOrEmpty() || phoneNumberRequired != null) {
            val shippingAddressParameters = JSONObject()

            allowedCountryCodes?.takeIf { it.isNotEmpty() }?.let {
                shippingAddressParameters.put("allowedCountryCodes", JSONArray(it))
            }
            phoneNumberRequired?.let { shippingAddressParameters.put("phoneNumberRequired", it) }

            request.put("shippingAddressParameters", shippingAddressParameters)
        }

        val options = shipping.options

        if (!options.isNullOrEmpty()) {
            request
                .put("shippingOptionRequired", true)
                .put(
                    "shippingOptionParameters",
                    buildShippingOptionParameters(options, shipping.defaultSelectedOptionId)
                )
        }
    }

    private fun createCallbackIntents(
        config: GooglePayConfig,
        callbacks: GooglePayPaymentSheetCallbacks?,
    ): List<String> {
        val hasShipping = config.shipping != null
        val hasShippingOptions = !config.shipping?.options.isNullOrEmpty()
        val hasBillingAddress = config.billingAddress != null

        return buildList {
            if (callbacks.authorizesPayment) {
                add("PAYMENT_AUTHORIZATION")
            }
            if (callbacks.updatesPaymentData && hasShipping) {
                add("SHIPPING_ADDRESS")
            }
            if (callbacks.updatesPaymentData && hasShippingOptions) {
                add("SHIPPING_OPTION")
            }
            if (callbacks.updatesPaymentData && callbacks.authorizesPayment && hasBillingAddress) {
                add("PAYMENT_METHOD")
            }
        }
    }

    private fun createDisplayItems(items: List<GooglePayDisplayItem>, currencyCode: String): JSONArray {
        val displayItems = JSONArray()

        items.forEach { item ->
            val displayItem = JSONObject()
                .put("label", item.label)
                .put("type", mapDisplayItemType(item.type))
                .put("price", formatDisplayItemAmount(item, currencyCode))

            item.status?.let { displayItem.put("status", mapDisplayItemStatus(it)) }

            displayItems.put(displayItem)
        }

        return displayItems
    }

    private fun formatDisplayItemAmount(item: GooglePayDisplayItem, currencyCode: String): String {
        if (item.amount < 0 && item.type == GooglePayDisplayItemType.DISCOUNT) {
            return "-${AmountFormatter.formatAmountInMajorUnits(-item.amount, currencyCode)}"
        }

        if (item.amount < 0) {
            throw ConfigurationException(
                "The $CONFIG_NAME parameter 'displayItems' can only have a negative amount for DISCOUNT items."
            )
        }

        return AmountFormatter.formatAmountInMajorUnits(item.amount, currencyCode)
    }

    private fun getCountryCode(paymentContext: PaymentContextWithAmount, config: GooglePayConfig): String {
        val acquirerCountryCode = config.acquirerCountryCode

        if (acquirerCountryCode != null) {
            validateCountryCode(CONFIG_NAME, "acquirerCountryCode", acquirerCountryCode)

            return acquirerCountryCode
        }

        val countryCode = paymentContext.countryCode
            ?: throw ConfigurationException(
                "Google Pay requires a country code. Set 'countryCode' in the PaymentContext or " +
                    "'acquirerCountryCode' in the $CONFIG_NAME."
            )

        validateCountryCode("PaymentContext", "countryCode", countryCode)

        return countryCode
    }

    private fun validateConfig(config: GooglePayConfig, callbacks: GooglePayPaymentSheetCallbacks?) {
        validateRequiredValue("pspid", config.pspid)
        validateRequiredValue("merchantName", config.merchantName)
        validateCardOptions(config.cards)
        validateCallbacks(config, callbacks)
        validateDisplayItems(config, callbacks)
        validateTotalStatus(config.checkoutOption, config.totalStatus)
        config.shipping?.let { validateShipping(it) }
    }

    private fun validateRequiredValue(name: String, value: String) {
        if (value.isBlank()) {
            throw ConfigurationException("The $CONFIG_NAME parameter '$name' is mandatory.")
        }

        if (value != value.trim()) {
            throw ConfigurationException(
                "The $CONFIG_NAME parameter '$name' must not contain leading or trailing whitespace."
            )
        }
    }

    private fun validateCountryCode(objectName: String, name: String, countryCode: String) {
        if (!countryCodePattern.matches(countryCode)) {
            throw ConfigurationException(
                "The $objectName parameter '$name' must be an uppercase ISO 3166-1 alpha-2 country code, " +
                    "but was '$countryCode'."
            )
        }
    }

    private fun validateCurrencyCode(currencyCode: String) {
        if (AmountFormatter.getFractionDigits(currencyCode) > MAX_FRACTION_DIGITS) {
            throw ConfigurationException(
                "The PaymentContext parameter 'currencyCode' must be a currency with at most two decimals for " +
                    "Google Pay, but was '$currencyCode'."
            )
        }
    }

    private fun validateCardOptions(cards: GooglePayCardOptions?) {
        val allowedIssuerCountryCodes = cards?.allowedIssuerCountryCodes.orEmpty()
        val blockedIssuerCountryCodes = cards?.blockedIssuerCountryCodes.orEmpty()

        if (allowedIssuerCountryCodes.isNotEmpty() && blockedIssuerCountryCodes.isNotEmpty()) {
            throw ConfigurationException(
                "The $CONFIG_NAME parameters 'cards.allowedIssuerCountryCodes' and " +
                    "'cards.blockedIssuerCountryCodes' cannot be used together."
            )
        }

        allowedIssuerCountryCodes.forEach { validateCountryCode(CONFIG_NAME, "cards.allowedIssuerCountryCodes", it) }
        blockedIssuerCountryCodes.forEach { validateCountryCode(CONFIG_NAME, "cards.blockedIssuerCountryCodes", it) }
    }

    private fun validateCallbacks(config: GooglePayConfig, callbacks: GooglePayPaymentSheetCallbacks?) {
        val shipping = config.shipping

        if (!shipping?.options.isNullOrEmpty() && !callbacks.updatesPaymentData) {
            throw ConfigurationException(
                "The $CONFIG_NAME parameter 'shipping.options' requires the payment data update callback."
            )
        }

        if (callbacks.updatesPaymentData && shipping != null && !callbacks.authorizesPayment) {
            throw ConfigurationException(
                "The payment data update callback with the $CONFIG_NAME parameter 'shipping' requires the payment " +
                    "authorization callback."
            )
        }

        val updatesBillingAddress = callbacks.authorizesPayment && config.billingAddress != null

        if (callbacks.updatesPaymentData && shipping == null && !updatesBillingAddress) {
            throw ConfigurationException(
                "The payment data update callback requires the $CONFIG_NAME parameter 'shipping', or the payment " +
                    "authorization callback with the $CONFIG_NAME parameter 'billingAddress'."
            )
        }
    }

    private fun validateDisplayItems(config: GooglePayConfig, callbacks: GooglePayPaymentSheetCallbacks?) {
        val hasDisplayItems = !config.displayItems.isNullOrEmpty()
        val hasTotalLabel = !config.totalLabel.isNullOrEmpty()
        val updatesShipping = callbacks.updatesPaymentData && config.shipping != null
        val usesSheetCallbacks = callbacks.authorizesPayment || updatesShipping

        if (usesSheetCallbacks && !(hasDisplayItems && hasTotalLabel)) {
            throw ConfigurationException(
                "The $CONFIG_NAME parameters 'displayItems' and 'totalLabel' are mandatory when the payment " +
                    "authorization callback, or the payment data update callback with 'shipping', is used."
            )
        }

        if (hasDisplayItems && !hasTotalLabel) {
            throw ConfigurationException(
                "The $CONFIG_NAME parameter 'totalLabel' is mandatory when 'displayItems' are set."
            )
        }
    }

    private fun validateShipping(shipping: GooglePayShippingConfig) {
        shipping.allowedCountryCodes?.forEach {
            validateCountryCode(CONFIG_NAME, "shipping.allowedCountryCodes", it)
        }

        val optionIds = shipping.options.orEmpty().map { it.id }

        if (optionIds.toSet().size != optionIds.size) {
            throw ConfigurationException("The $CONFIG_NAME parameter 'shipping.options' must have unique ids.")
        }

        val defaultSelectedOptionId = shipping.defaultSelectedOptionId

        if (!defaultSelectedOptionId.isNullOrEmpty() && defaultSelectedOptionId !in optionIds) {
            throw ConfigurationException(
                "The $CONFIG_NAME parameter 'shipping.defaultSelectedOptionId' '$defaultSelectedOptionId' does not " +
                    "match any shipping option."
            )
        }
    }

    private fun mapCheckoutOption(checkoutOption: GooglePayCheckoutOption): String {
        return when (checkoutOption) {
            GooglePayCheckoutOption.DEFAULT -> "DEFAULT"
            GooglePayCheckoutOption.COMPLETE_IMMEDIATE_PURCHASE -> "COMPLETE_IMMEDIATE_PURCHASE"
            GooglePayCheckoutOption.CONTINUE_TO_REVIEW -> "CONTINUE_TO_REVIEW"
        }
    }

    private fun mapTotalStatus(totalStatus: GooglePayTotalStatus): String {
        return when (totalStatus) {
            GooglePayTotalStatus.FINAL -> "FINAL"
            GooglePayTotalStatus.ESTIMATED -> "ESTIMATED"
        }
    }

    private fun mapDisplayItemStatus(displayItemStatus: GooglePayDisplayItemStatus): String {
        return when (displayItemStatus) {
            GooglePayDisplayItemStatus.FINAL -> "FINAL"
            GooglePayDisplayItemStatus.PENDING -> "PENDING"
        }
    }

    private fun mapAddressFormat(addressFormat: GooglePayAddressFormat): String {
        return when (addressFormat) {
            GooglePayAddressFormat.MIN -> "MIN"
            GooglePayAddressFormat.FULL -> "FULL"
        }
    }

    private fun mapDisplayItemType(displayItemType: GooglePayDisplayItemType): String {
        return when (displayItemType) {
            GooglePayDisplayItemType.SUBTOTAL -> "SUBTOTAL"
            GooglePayDisplayItemType.LINE_ITEM -> "LINE_ITEM"
            GooglePayDisplayItemType.TAX -> "TAX"
            GooglePayDisplayItemType.SHIPPING_OPTION -> "SHIPPING_OPTION"
            GooglePayDisplayItemType.DISCOUNT -> "DISCOUNT"
        }
    }

    private val GooglePayPaymentSheetCallbacks?.authorizesPayment: Boolean
        get() = this?.onPaymentAuthorized != null

    private val GooglePayPaymentSheetCallbacks?.updatesPaymentData: Boolean
        get() = this?.onPaymentDataChanged != null
}
