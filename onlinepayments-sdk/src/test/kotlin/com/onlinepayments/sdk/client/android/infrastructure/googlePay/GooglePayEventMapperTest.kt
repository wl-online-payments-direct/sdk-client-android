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
import com.onlinepayments.sdk.client.android.domain.PaymentContextWithAmount
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayAuthorizationResult
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayCardFundingSource
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayConfig
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayDisplayItem
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayDisplayItemType
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayPaymentDataChange
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayCallbackTrigger
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayPaymentDataUpdate
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayShippingOption
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePaySheetError
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePaySheetErrorReason
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayTotalStatus
import org.json.JSONObject
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class GooglePayEventMapperTest {
    private val paymentContext = PaymentContextWithAmount(AmountOfMoneyWithAmount(1057L, "EUR"), "NL")
    private val config = GooglePayConfig("TestPSPID", "Test Merchant", totalLabel = "Total")
    private val subtotal = GooglePayDisplayItem("Subtotal", GooglePayDisplayItemType.SUBTOTAL, 1057L)

    @Test
    fun `mapGooglePayError maps a Google error to GooglePayException, preserving the message and the status code`() {
        val exception = GooglePayEventMapper.mapGooglePayError(
            Status(WalletConstants.ERROR_CODE_BUYER_ACCOUNT_ERROR, "The buyer account cannot be used.")
        )

        assertEquals("The buyer account cannot be used.", exception.message)
        assertEquals("BUYER_ACCOUNT_ERROR", exception.metadata?.get("reason"))
        assertEquals(WalletConstants.ERROR_CODE_BUYER_ACCOUNT_ERROR, exception.metadata?.get("statusCode"))
    }

    @Test
    fun `mapGooglePayError falls back to the default message when the Google error has no message`() {
        val exception = GooglePayEventMapper.mapGooglePayError(Status(CommonStatusCodes.DEVELOPER_ERROR))

        assertEquals("Google Pay could not complete the payment.", exception.message)
        assertEquals("DEVELOPER_ERROR", exception.metadata?.get("reason"))
        assertEquals(CommonStatusCodes.DEVELOPER_ERROR, exception.metadata?.get("statusCode"))
    }

    @Test
    fun `isCancellation returns true only for a CANCELED or USER_CANCELLED Google status`() {
        assertTrue(GooglePayEventMapper.isCancellation(Status(CommonStatusCodes.CANCELED)))
        assertTrue(GooglePayEventMapper.isCancellation(Status(WalletConstants.ERROR_CODE_USER_CANCELLED)))
        assertFalse(GooglePayEventMapper.isCancellation(Status(CommonStatusCodes.INTERNAL_ERROR)))
    }

    @Test
    fun `mapPaymentResult maps the token and the total`() {
        val paymentData = JSONObject()
            .put("paymentMethodData", JSONObject().put("tokenizationData", JSONObject().put("token", TOKEN)))

        val result = GooglePayEventMapper.mapPaymentResult(paymentData.toString(), AmountOfMoneyWithAmount(1557L, "EUR"))

        assertEquals(TOKEN, result.encryptedPaymentData)
        assertEquals(1557L, result.total.amount)
        assertEquals("EUR", result.total.currencyCode)
        assertNull(result.cardDescription)
        assertNull(result.email)
        assertNull(result.shippingAddress)
        assertNull(result.billingAddress)
        assertNull(result.shippingOptionId)
    }

    @Test
    fun `mapPaymentResult maps all fields`() {
        val result = GooglePayEventMapper.mapPaymentResult(createPaymentData().toString(), AmountOfMoneyWithAmount(1557L, "EUR"))
        val shippingAddress = result.shippingAddress!!
        val billingAddress = result.billingAddress!!

        assertEquals(TOKEN, result.encryptedPaymentData)
        assertEquals("Visa •••• 1111", result.cardDescription)
        assertEquals("buyer@example.com", result.email)
        assertEquals("express", result.shippingOptionId)
        assertEquals("Jan Jansen", shippingAddress.name)
        assertEquals("Damrak 1", shippingAddress.address1)
        assertEquals("Floor 2", shippingAddress.address2)
        assertNull(shippingAddress.address3)
        assertEquals("Amsterdam", shippingAddress.locality)
        assertEquals("NH", shippingAddress.administrativeArea)
        assertEquals("1012 LG", shippingAddress.postalCode)
        assertEquals("NL", shippingAddress.countryCode)
        assertEquals("+31 20 123 4567", shippingAddress.phoneNumber)
        assertEquals("Card Holder", billingAddress.name)
        assertEquals("BE", billingAddress.countryCode)
    }

    @Test
    fun `mapPaymentResult maps missing and empty address fields to null`() {
        val paymentData = createPaymentData()
            .put("shippingAddress", JSONObject().put("locality", "Brussels").put("administrativeArea", ""))

        val result = GooglePayEventMapper.mapPaymentResult(paymentData.toString(), AmountOfMoneyWithAmount(1557L, "EUR"))

        assertEquals("Brussels", result.shippingAddress?.locality)
        assertNull(result.shippingAddress?.administrativeArea)
        assertNull(result.shippingAddress?.countryCode)
    }

    @Test
    fun `mapPaymentDataChange maps all fields`() {
        val intermediatePaymentData = JSONObject()
            .put("callbackTrigger", "SHIPPING_ADDRESS")
            .put(
                "shippingAddress",
                JSONObject()
                    .put("locality", "Amsterdam")
                    .put("administrativeArea", "NH")
                    .put("postalCode", "1012")
                    .put("countryCode", "NL")
            )
            .put("shippingOptionData", JSONObject().put("id", "standard"))
            .put(
                "paymentMethodData",
                JSONObject().put(
                    "info",
                    JSONObject()
                        .put("cardNetwork", "VISA")
                        .put("cardFundingSource", "DEBIT")
                        .put("billingAddress", JSONObject().put("countryCode", "BE").put("postalCode", "1000"))
                )
            )

        val change = GooglePayEventMapper.mapPaymentDataChange(intermediatePaymentData.toString())

        assertEquals(GooglePayCallbackTrigger.SHIPPING_ADDRESS, change.callbackTrigger)
        assertEquals("Amsterdam", change.shippingAddress?.locality)
        assertEquals("NH", change.shippingAddress?.administrativeArea)
        assertEquals("1012", change.shippingAddress?.postalCode)
        assertEquals("NL", change.shippingAddress?.countryCode)
        assertEquals("standard", change.shippingOptionId)
        assertEquals("VISA", change.card?.network)
        assertEquals(GooglePayCardFundingSource.DEBIT, change.card?.fundingSource)
        assertEquals("BE", change.card?.billingAddress?.countryCode)
    }

    @Test
    fun `mapAuthorizationResult maps a successful result to SUCCESS`() {
        val result = JSONObject(
            GooglePayEventMapper.mapAuthorizationResult(GooglePayAuthorizationResult.success(), createActivePayment())
        )

        assertEquals("SUCCESS", result.getString("transactionState"))
        assertFalse(result.has("error"))
    }

    @Test
    fun `mapAuthorizationResult maps a failed result without a reason to OTHER_ERROR with PAYMENT_AUTHORIZATION`() {
        val result = JSONObject(
            GooglePayEventMapper.mapAuthorizationResult(
                GooglePayAuthorizationResult.failure("The payment was declined."),
                createActivePayment()
            )
        )
        val error = result.getJSONObject("error")

        assertEquals("ERROR", result.getString("transactionState"))
        assertEquals("OTHER_ERROR", error.getString("reason"))
        assertEquals("The payment was declined.", error.getString("message"))
        assertEquals("PAYMENT_AUTHORIZATION", error.getString("intent"))
    }

    @Test
    fun `mapAuthorizationResult maps a failed result to ERROR with the intent of its reason`() {
        val result = JSONObject(
            GooglePayEventMapper.mapAuthorizationResult(
                GooglePayAuthorizationResult.failure(
                    "We do not ship to this address.",
                    GooglePaySheetErrorReason.SHIPPING_ADDRESS_UNSERVICEABLE
                ),
                createActivePayment(listOf("PAYMENT_AUTHORIZATION", "SHIPPING_ADDRESS"))
            )
        )
        val error = result.getJSONObject("error")

        assertEquals("ERROR", result.getString("transactionState"))
        assertEquals("SHIPPING_ADDRESS_UNSERVICEABLE", error.getString("reason"))
        assertEquals("SHIPPING_ADDRESS", error.getString("intent"))
    }

    @Test
    fun `mapPaymentDataUpdate maps the update to the Google update and keeps the new state`() {
        val activePayment = createActivePayment(listOf("PAYMENT_AUTHORIZATION", "SHIPPING_ADDRESS", "SHIPPING_OPTION"))
        val update = GooglePayPaymentDataUpdate(
            total = 1857L,
            displayItems = listOf(subtotal, GooglePayDisplayItem("Shipping", GooglePayDisplayItemType.SHIPPING_OPTION, 800L)),
            shippingOptions = listOf(
                GooglePayShippingOption("standard", "Standard"),
                GooglePayShippingOption("express", "Express")
            )
        )

        val result = JSONObject(
            GooglePayEventMapper.mapPaymentDataUpdate(
                activePayment,
                createChange(GooglePayCallbackTrigger.SHIPPING_OPTION, "express"),
                update
            )
        )
        val transactionInfo = result.getJSONObject("newTransactionInfo")
        val shippingOptionParameters = result.getJSONObject("newShippingOptionParameters")

        assertEquals("18.57", transactionInfo.getString("totalPrice"))
        assertEquals("FINAL", transactionInfo.getString("totalPriceStatus"))
        assertEquals(2, transactionInfo.getJSONArray("displayItems").length())
        assertEquals(2, shippingOptionParameters.getJSONArray("shippingOptions").length())
        assertEquals("express", shippingOptionParameters.getString("defaultSelectedOptionId"))
        assertFalse(result.has("error"))
        assertEquals(1857L, activePayment.transactionState.total)
    }

    @Test
    fun `mapPaymentDataUpdate maps the sheet error with the intent of its reason or of the callback`() {
        val activePayment = createActivePayment(listOf("PAYMENT_AUTHORIZATION", "SHIPPING_ADDRESS", "SHIPPING_OPTION"))

        val reasonError = JSONObject(
            GooglePayEventMapper.mapPaymentDataUpdate(
                activePayment,
                createChange(GooglePayCallbackTrigger.SHIPPING_ADDRESS),
                GooglePayPaymentDataUpdate(
                    error = GooglePaySheetError(GooglePaySheetErrorReason.SHIPPING_OPTION_INVALID, "Not available.")
                )
            )
        ).getJSONObject("error")
        val otherError = JSONObject(
            GooglePayEventMapper.mapPaymentDataUpdate(
                activePayment,
                createChange(GooglePayCallbackTrigger.SHIPPING_ADDRESS),
                GooglePayPaymentDataUpdate(error = GooglePaySheetError(GooglePaySheetErrorReason.OTHER_ERROR, "Try again."))
            )
        ).getJSONObject("error")

        assertEquals("SHIPPING_OPTION_INVALID", reasonError.getString("reason"))
        assertEquals("SHIPPING_OPTION", reasonError.getString("intent"))
        assertEquals("OTHER_ERROR", otherError.getString("reason"))
        assertEquals("Try again.", otherError.getString("message"))
        assertEquals("SHIPPING_ADDRESS", otherError.getString("intent"))
    }

    @Test
    fun `createDefaultPaymentDataUpdate creates an OTHER_ERROR with the default message and the callback intent`() {
        val error = JSONObject(
            GooglePayEventMapper.createDefaultPaymentDataUpdate(
                createActivePayment(listOf("PAYMENT_AUTHORIZATION", "SHIPPING_ADDRESS", "SHIPPING_OPTION")),
                GooglePayCallbackTrigger.SHIPPING_OPTION
            )
        ).getJSONObject("error")

        assertEquals("OTHER_ERROR", error.getString("reason"))
        assertEquals("The payment could not be completed. Please try again.", error.getString("message"))
        assertEquals("SHIPPING_OPTION", error.getString("intent"))
    }

    private fun createActivePayment(callbackIntents: List<String> = listOf("PAYMENT_AUTHORIZATION")) =
        GooglePayActivePayment(
            paymentContext = paymentContext,
            config = config,
            callbackIntents = callbackIntents,
            transactionState = GooglePayTransactionState(1057L, GooglePayTotalStatus.FINAL, listOf(subtotal)),
        )

    private fun createChange(callbackTrigger: GooglePayCallbackTrigger, shippingOptionId: String? = null) =
        GooglePayPaymentDataChange(callbackTrigger, null, shippingOptionId, null)

    private fun createPaymentData(): JSONObject {
        return JSONObject()
            .put("email", "buyer@example.com")
            .put(
                "paymentMethodData",
                JSONObject()
                    .put("description", "Visa •••• 1111")
                    .put("tokenizationData", JSONObject().put("token", TOKEN))
                    .put(
                        "info",
                        JSONObject().put(
                            "billingAddress",
                            JSONObject().put("name", "Card Holder").put("countryCode", "BE")
                        )
                    )
            )
            .put(
                "shippingAddress",
                JSONObject()
                    .put("name", "Jan Jansen")
                    .put("address1", "Damrak 1")
                    .put("address2", "Floor 2")
                    .put("address3", "")
                    .put("locality", "Amsterdam")
                    .put("administrativeArea", "NH")
                    .put("postalCode", "1012 LG")
                    .put("countryCode", "NL")
                    .put("phoneNumber", "+31 20 123 4567")
            )
            .put("shippingOptionData", JSONObject().put("id", "express"))
    }

    private companion object {
        private const val TOKEN = "{\"signature\":\"test\",\"protocolVersion\":\"ECv2\"}"
    }
}
