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

import com.onlinepayments.sdk.client.android.domain.AmountOfMoneyWithAmount
import com.onlinepayments.sdk.client.android.domain.PaymentContextWithAmount
import com.onlinepayments.sdk.client.android.domain.exceptions.ConfigurationException
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayAddressFormat
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayAuthorizationResult
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayBillingAddressConfig
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayCardOptions
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayCheckoutOption
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayConfig
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayDisplayItem
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayDisplayItemStatus
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayDisplayItemType
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayPaymentDataUpdate
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayShippingConfig
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayShippingOption
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayTotalStatus
import com.onlinepayments.sdk.client.android.domain.paymentProduct.specificData.PaymentProduct320SpecificData
import com.onlinepayments.sdk.client.android.facade.listeners.GooglePayPaymentSheetCallbacks
import org.json.JSONArray
import org.json.JSONObject
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class GooglePayRequestBuilderTest {
    private val specificData =
        PaymentProduct320SpecificData("worldlineingenicoogone", mutableListOf("MASTERCARD", "VISA"))
    private val paymentContext = PaymentContextWithAmount(AmountOfMoneyWithAmount(1057L, "EUR"), "NL")
    private val config = GooglePayConfig("TestPSPID", "Test Merchant")
    private val displayItems = listOf(GooglePayDisplayItem("Subtotal", GooglePayDisplayItemType.SUBTOTAL, 1057L))
    private val callbacks = GooglePayPaymentSheetCallbacks(
        onPaymentAuthorized = { _, completion -> completion.complete(GooglePayAuthorizationResult.success()) },
        onPaymentDataChanged = { _, completion -> completion.complete(GooglePayPaymentDataUpdate()) }
    )

    @Test
    fun `buildIsReadyToPayRequest builds the request with the card payment method`() {
        val request = GooglePayRequestBuilder.buildIsReadyToPayRequest(listOf("MASTERCARD", "VISA"))

        assertEquals(2, request.getInt("apiVersion"))
        assertEquals(0, request.getInt("apiVersionMinor"))

        val paymentMethods = request.getJSONArray("allowedPaymentMethods")
        val paymentMethod = paymentMethods.getJSONObject(0)
        val parameters = paymentMethod.getJSONObject("parameters")

        assertEquals(1, paymentMethods.length())
        assertEquals("CARD", paymentMethod.getString("type"))
        assertEquals(listOf("PAN_ONLY", "CRYPTOGRAM_3DS"), parameters.getJSONArray("allowedAuthMethods").toList())
        assertEquals(listOf("MASTERCARD", "VISA"), parameters.getJSONArray("allowedCardNetworks").toList())
        assertFalse(paymentMethod.has("tokenizationSpecification"))
    }

    @Test
    fun `buildGooglePayRequests builds the payment data request from specificData, context and config`() {
        val request = GooglePayRequestBuilder.buildGooglePayRequests(specificData, paymentContext, config)
            .paymentDataRequest

        val paymentMethod = request.getJSONArray("allowedPaymentMethods").getJSONObject(0)
        val tokenizationSpecification = paymentMethod.getJSONObject("tokenizationSpecification")
        val transactionInfo = request.getJSONObject("transactionInfo")

        assertEquals(2, request.getInt("apiVersion"))
        assertEquals(0, request.getInt("apiVersionMinor"))
        assertEquals("Test Merchant", request.getJSONObject("merchantInfo").getString("merchantName"))
        assertEquals("PAYMENT_GATEWAY", tokenizationSpecification.getString("type"))
        assertEquals(
            "worldlineingenicoogone",
            tokenizationSpecification.getJSONObject("parameters").getString("gateway")
        )
        assertEquals(
            "TestPSPID",
            tokenizationSpecification.getJSONObject("parameters").getString("gatewayMerchantId")
        )
        assertEquals("FINAL", transactionInfo.getString("totalPriceStatus"))
        assertEquals("10.57", transactionInfo.getString("totalPrice"))
        assertEquals("EUR", transactionInfo.getString("currencyCode"))
        assertEquals("NL", transactionInfo.getString("countryCode"))
    }

    @Test
    fun `buildGooglePayRequests passes the card networks exactly as returned by the API`() {
        val networks = mutableListOf<String?>("VISA", "AMEX", "MASTERCARD")
        val requests = GooglePayRequestBuilder.buildGooglePayRequests(
            PaymentProduct320SpecificData("worldlineingenicoogone", networks),
            paymentContext,
            config
        )

        assertEquals(listOf("VISA", "AMEX", "MASTERCARD"), cardParameters(requests.isReadyToPayRequest).networks())
        assertEquals(listOf("VISA", "AMEX", "MASTERCARD"), cardParameters(requests.paymentDataRequest).networks())
        assertEquals(
            listOf("VISA", "AMEX", "MASTERCARD"),
            requests.allowedPaymentMethods.getJSONObject(0).getJSONObject("parameters").networks()
        )
    }

    @Test
    fun `buildGooglePayRequests uses acquirerCountryCode instead of the payment context country code`() {
        val request = buildPaymentDataRequest(config.copy(acquirerCountryCode = "BE"))

        assertEquals("BE", request.getJSONObject("transactionInfo").getString("countryCode"))
    }

    @Test
    fun `buildGooglePayRequests sets checkoutOption when provided`() {
        val request = buildPaymentDataRequest(config.copy(checkoutOption = GooglePayCheckoutOption.COMPLETE_IMMEDIATE_PURCHASE))

        assertEquals(
            "COMPLETE_IMMEDIATE_PURCHASE",
            request.getJSONObject("transactionInfo").getString("checkoutOption")
        )
    }

    @Test
    fun `buildGooglePayRequests maps the card options to the card parameters`() {
        val cards = GooglePayCardOptions(
            allowsCredit = false,
            allowsPrepaid = true,
            allowedIssuerCountryCodes = listOf("NL", "BE")
        )
        val parameters = cardParameters(buildPaymentDataRequest(config.copy(cards = cards)))

        assertFalse(parameters.getBoolean("allowCreditCards"))
        assertTrue(parameters.getBoolean("allowPrepaidCards"))
        assertEquals(listOf("NL", "BE"), parameters.getJSONArray("allowedIssuerCountryCodes").toList())
    }

    @Test
    fun `buildGooglePayRequests maps blockedIssuerCountryCodes to blockedIssuerCountryCodes`() {
        val cards = GooglePayCardOptions(blockedIssuerCountryCodes = listOf("US"))
        val parameters = cardParameters(buildPaymentDataRequest(config.copy(cards = cards)))

        assertEquals(listOf("US"), parameters.getJSONArray("blockedIssuerCountryCodes").toList())
        assertFalse(parameters.has("allowedIssuerCountryCodes"))
    }

    @Test
    fun `buildGooglePayRequests omits the optional fields that are not configured`() {
        val request = buildPaymentDataRequest(config)
        val parameters = cardParameters(request)
        val transactionInfo = request.getJSONObject("transactionInfo")

        listOf("callbackIntents", "emailRequired", "shippingAddressRequired", "shippingOptionRequired")
            .forEach { assertFalse(request.has(it), it) }
        listOf("checkoutOption", "displayItems", "totalPriceLabel").forEach { assertFalse(transactionInfo.has(it), it) }
        listOf("allowCreditCards", "allowPrepaidCards", "billingAddressRequired")
            .forEach { assertFalse(parameters.has(it), it) }
    }

    @Test
    fun `buildGooglePayRequests omits an empty issuer country list`() {
        val parameters = cardParameters(
            buildPaymentDataRequest(config.copy(cards = GooglePayCardOptions(allowedIssuerCountryCodes = emptyList())))
        )

        assertFalse(parameters.has("allowedIssuerCountryCodes"))
    }

    @Test
    fun `buildGooglePayRequests requests the email address when emailRequired is set`() {
        val request = buildPaymentDataRequest(config.copy(emailRequired = true))

        assertTrue(request.getBoolean("emailRequired"))
    }

    @Test
    fun `buildGooglePayRequests maps the shipping config to the shipping fields`() {
        val shipping = GooglePayShippingConfig(allowedCountryCodes = listOf("NL", "BE"), phoneNumberRequired = true)
        val request = buildPaymentDataRequest(config.copy(shipping = shipping))
        val shippingAddressParameters = request.getJSONObject("shippingAddressParameters")

        assertTrue(request.getBoolean("shippingAddressRequired"))
        assertEquals(listOf("NL", "BE"), shippingAddressParameters.getJSONArray("allowedCountryCodes").toList())
        assertTrue(shippingAddressParameters.getBoolean("phoneNumberRequired"))
    }

    @Test
    fun `buildGooglePayRequests requests the shipping address without parameters for an empty shipping config`() {
        val request = buildPaymentDataRequest(config.copy(shipping = GooglePayShippingConfig()))

        assertTrue(request.getBoolean("shippingAddressRequired"))
        assertFalse(request.has("shippingAddressParameters"))
    }

    @Test
    fun `buildGooglePayRequests maps the billing address config to the card parameters of every request`() {
        val billingAddress = GooglePayBillingAddressConfig(GooglePayAddressFormat.FULL, phoneNumberRequired = true)
        val requests = GooglePayRequestBuilder.buildGooglePayRequests(
            specificData,
            paymentContext,
            config.copy(billingAddress = billingAddress)
        )

        listOf(
            cardParameters(requests.isReadyToPayRequest),
            cardParameters(requests.paymentDataRequest),
            requests.allowedPaymentMethods.getJSONObject(0).getJSONObject("parameters")
        ).forEach { parameters ->
            val billingAddressParameters = parameters.getJSONObject("billingAddressParameters")

            assertTrue(parameters.getBoolean("billingAddressRequired"))
            assertEquals("FULL", billingAddressParameters.getString("format"))
            assertTrue(billingAddressParameters.getBoolean("phoneNumberRequired"))
        }
    }

    @Test
    fun `buildGooglePayRequests maps the display items, total label and total status to the transaction info`() {
        val items = listOf(
            GooglePayDisplayItem("Subtotal", GooglePayDisplayItemType.SUBTOTAL, 1057L),
            GooglePayDisplayItem("Shipping", GooglePayDisplayItemType.SHIPPING_OPTION, 500L, status = GooglePayDisplayItemStatus.PENDING)
        )
        val request = buildPaymentDataRequest(
            config.copy(displayItems = items, totalLabel = "Total", totalStatus = GooglePayTotalStatus.ESTIMATED)
        )
        val transactionInfo = request.getJSONObject("transactionInfo")
        val subtotal = transactionInfo.getJSONArray("displayItems").getJSONObject(0)
        val shipping = transactionInfo.getJSONArray("displayItems").getJSONObject(1)

        assertEquals("Total", transactionInfo.getString("totalPriceLabel"))
        assertEquals("ESTIMATED", transactionInfo.getString("totalPriceStatus"))
        assertEquals("Subtotal", subtotal.getString("label"))
        assertEquals("SUBTOTAL", subtotal.getString("type"))
        assertEquals("10.57", subtotal.getString("price"))
        assertFalse(subtotal.has("status"))
        assertEquals("SHIPPING_OPTION", shipping.getString("type"))
        assertEquals("5.00", shipping.getString("price"))
        assertEquals("PENDING", shipping.getString("status"))
    }

    @Test
    fun `buildGooglePayRequests registers only the payment authorization when only onPaymentAuthorized is set`() {
        val request = GooglePayRequestBuilder.buildGooglePayRequests(
            specificData,
            paymentContext,
            config.copy(displayItems = displayItems, totalLabel = "Total"),
            GooglePayPaymentSheetCallbacks(onPaymentAuthorized = callbacks.onPaymentAuthorized)
        ).paymentDataRequest

        assertEquals(listOf("PAYMENT_AUTHORIZATION"), request.getJSONArray("callbackIntents").toList())
    }

    @Test
    fun `buildGooglePayRequests registers the shipping callbacks when both callbacks and shipping options are set`() {
        val shipping = GooglePayShippingConfig(options = listOf(GooglePayShippingOption("standard", "Standard")))
        val request = GooglePayRequestBuilder.buildGooglePayRequests(
            specificData,
            paymentContext,
            config.copy(shipping = shipping, displayItems = displayItems, totalLabel = "Total"),
            callbacks
        ).paymentDataRequest

        assertEquals(
            listOf("PAYMENT_AUTHORIZATION", "SHIPPING_ADDRESS", "SHIPPING_OPTION"),
            request.getJSONArray("callbackIntents").toList()
        )
        assertTrue(request.getBoolean("shippingOptionRequired"))
    }

    @Test
    fun `buildGooglePayRequests validates the payment context country code when acquirerCountryCode is not set`() {
        val exception = assertFailsWith<ConfigurationException> {
            GooglePayRequestBuilder.buildGooglePayRequests(
                specificData,
                PaymentContextWithAmount(AmountOfMoneyWithAmount(1057L, "EUR"), "nl"),
                config
            )
        }

        assertEquals(
            "The PaymentContext parameter 'countryCode' must be an uppercase ISO 3166-1 alpha-2 country code, " +
                "but was 'nl'.",
            exception.message
        )
    }

    @Test
    fun `buildGooglePayRequests rejects currencies with more than two decimals`() {
        listOf("BHD", "CLF").forEach { currencyCode ->
            val exception = assertFailsWith<ConfigurationException> {
                GooglePayRequestBuilder.buildGooglePayRequests(
                    specificData,
                    PaymentContextWithAmount(AmountOfMoneyWithAmount(1057L, currencyCode), "NL"),
                    config
                )
            }

            assertEquals(
                "The PaymentContext parameter 'currencyCode' must be a currency with at most two decimals for " +
                    "Google Pay, but was '$currencyCode'.",
                exception.message
            )
        }
    }

    @Test
    fun `buildGooglePayRequests propagates the amount errors from the formatter`() {
        val exception = assertFailsWith<ConfigurationException> {
            GooglePayRequestBuilder.buildGooglePayRequests(
                specificData,
                PaymentContextWithAmount(AmountOfMoneyWithAmount(-1L, "EUR"), "NL"),
                config
            )
        }

        assertEquals("Transaction amount must be a non-negative integer.", exception.message)
    }

    @Test
    fun `buildTransactionInfo builds the transaction info from the state and the context currency and country`() {
        val state = GooglePayTransactionState(1557L, GooglePayTotalStatus.FINAL, displayItems)
        val transactionInfo = GooglePayRequestBuilder.buildTransactionInfo(
            paymentContext,
            config.copy(totalLabel = "Total"),
            state
        )

        assertEquals("15.57", transactionInfo.getString("totalPrice"))
        assertEquals("FINAL", transactionInfo.getString("totalPriceStatus"))
        assertEquals("EUR", transactionInfo.getString("currencyCode"))
        assertEquals("NL", transactionInfo.getString("countryCode"))
        assertEquals("Total", transactionInfo.getString("totalPriceLabel"))
        assertEquals(1, transactionInfo.getJSONArray("displayItems").length())
    }

    @Test
    fun `buildTransactionInfo uses acquirerCountryCode as the country code`() {
        val state = GooglePayTransactionState(1057L, GooglePayTotalStatus.FINAL, emptyList())
        val transactionInfo = GooglePayRequestBuilder.buildTransactionInfo(
            paymentContext,
            config.copy(acquirerCountryCode = "BE"),
            state
        )

        assertEquals("BE", transactionInfo.getString("countryCode"))
    }

    @Test
    fun `buildShippingOptionParameters maps the shipping options without a default option`() {
        val parameters = GooglePayRequestBuilder.buildShippingOptionParameters(
            listOf(
                GooglePayShippingOption("standard", "Standard", "3-5 days"),
                GooglePayShippingOption("express", "Express")
            ),
            null
        )
        val shippingOptions = parameters.getJSONArray("shippingOptions")

        assertEquals(2, shippingOptions.length())
        assertEquals("standard", shippingOptions.getJSONObject(0).getString("id"))
        assertEquals("Standard", shippingOptions.getJSONObject(0).getString("label"))
        assertEquals("3-5 days", shippingOptions.getJSONObject(0).getString("description"))
        assertFalse(shippingOptions.getJSONObject(1).has("description"))
        assertFalse(parameters.has("defaultSelectedOptionId"))
    }

    @Test
    fun `validateTotalStatus throws ConfigurationException for COMPLETE_IMMEDIATE_PURCHASE with ESTIMATED`() {
        val exception = assertFailsWith<ConfigurationException> {
            GooglePayRequestBuilder.validateTotalStatus(GooglePayCheckoutOption.COMPLETE_IMMEDIATE_PURCHASE, GooglePayTotalStatus.ESTIMATED)
        }

        assertEquals(
            "The GooglePayConfig parameter 'checkoutOption' COMPLETE_IMMEDIATE_PURCHASE cannot be used with 'totalStatus' ESTIMATED.",
            exception.message
        )
    }

    private fun buildPaymentDataRequest(config: GooglePayConfig): JSONObject {
        return GooglePayRequestBuilder.buildGooglePayRequests(specificData, paymentContext, config).paymentDataRequest
    }

    private fun cardParameters(request: JSONObject): JSONObject {
        return request.getJSONArray("allowedPaymentMethods").getJSONObject(0).getJSONObject("parameters")
    }

    private fun JSONObject.networks(): List<Any> = getJSONArray("allowedCardNetworks").toList()

    private fun JSONArray.toList(): List<Any> = (0 until length()).map { get(it) }
}
