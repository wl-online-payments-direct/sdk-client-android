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

package com.onlinepayments.sdk.client.android.domain.googlePay

import com.onlinepayments.sdk.client.android.domain.AmountOfMoneyWithAmount
import com.onlinepayments.sdk.client.android.domain.exceptions.SdkException
import com.onlinepayments.sdk.client.android.facade.listeners.GooglePayEventListener
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GooglePayModelsTest {

    @Test
    fun `copy of the config does not change with the original`() {
        val config = GooglePayConfig(pspid = "MyPSPID", merchantName = "My Shop")
        val copy = config.copy()

        config.emailRequired = true

        assertNull(copy.emailRequired)
    }

    @Test
    fun `event listener does not need onPaymentCancel`() {
        var successCount = 0
        val listener = object : GooglePayEventListener {
            override fun onPaymentSuccess(result: GooglePayPaymentResult) {
                successCount++
            }

            override fun onPaymentError(exception: SdkException) = Unit
        }

        listener.onPaymentCancel()

        assertEquals(0, successCount)
    }

    @Test
    fun `toString masks the token and the personal data`() {
        val address = GooglePayAddress(
            name = "Jan Jansen",
            address1 = "Damrak 1",
            address2 = null,
            address3 = null,
            locality = "Amsterdam",
            administrativeArea = "NH",
            postalCode = "1012 LG",
            countryCode = "NL",
            phoneNumber = "+31 20 123 4567",
        )
        val result = GooglePayPaymentResult(
            encryptedPaymentData = "{\"signature\":\"MEUCIQ\"}",
            cardDescription = "Visa •••• 1111",
            total = AmountOfMoneyWithAmount(1057L, "EUR"),
            email = "buyer@example.com",
            shippingAddress = address,
            billingAddress = null,
            shippingOptionId = "express",
        )
        val partialAddress = GooglePayPartialAddress("Amsterdam", "NH", "1012 LG", "NL")

        assertEquals(
            "GooglePayPaymentResult(encryptedPaymentData=********, cardDescription=Visa •••• 1111, " +
                "total=AmountOfMoneyWithAmount(amount=1057, currencyCode=EUR), email=*****************, " +
                "shippingAddress=GooglePayAddress(name=**********, address1=********, address2=null, " +
                "address3=null, locality=Amsterdam, administrativeArea=NH, postalCode=*******, countryCode=NL, " +
                "phoneNumber=***************), billingAddress=null, shippingOptionId=express)",
            result.toString()
        )
        assertEquals(
            "GooglePayPartialAddress(locality=Amsterdam, administrativeArea=NH, postalCode=*******, countryCode=NL)",
            partialAddress.toString()
        )
    }
}
