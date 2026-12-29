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
import com.onlinepayments.sdk.client.android.infrastructure.utils.PersonalDataMasker
import java.io.Serializable

/**
 * Result of a successful Google Pay payment.
 *
 * @param encryptedPaymentData the payment token returned by Google, used in Create Payment; `null` in
 * onPaymentSuccess when onPaymentAuthorized is used, because the token was already passed there
 * @param cardDescription a description of the selected card for the customer, for example "Visa •••• 1234";
 * do not parse it
 * @param total the final total amount in the smallest possible denominator of the currency, with the currency of
 * the payment context
 * @param email the customer's email address, when it was requested
 * @param shippingAddress the shipping address, when it was requested
 * @param billingAddress the billing address of the selected card, when it was requested
 * @param shippingOptionId the id of the selected shipping option, when shipping options were shown
 */
@ConsistentCopyVisibility
data class GooglePayPaymentResult internal constructor(
    val encryptedPaymentData: String?,
    val cardDescription: String?,
    val total: AmountOfMoneyWithAmount,
    val email: String?,
    val shippingAddress: GooglePayAddress?,
    val billingAddress: GooglePayAddress?,
    val shippingOptionId: String?,
) : Serializable {

    /**
     * Returns the text of the result with the payment token and the email address masked.
     */
    override fun toString(): String {
        return "GooglePayPaymentResult(" +
            "encryptedPaymentData=${PersonalDataMasker.maskEncryptedData(encryptedPaymentData)}, " +
            "cardDescription=$cardDescription, " +
            "total=AmountOfMoneyWithAmount(amount=${total.amount}, currencyCode=${total.currencyCode}), " +
            "email=${PersonalDataMasker.maskPersonalData(email)}, " +
            "shippingAddress=$shippingAddress, " +
            "billingAddress=$billingAddress, " +
            "shippingOptionId=$shippingOptionId)"
    }

    companion object {
        @Suppress("Unused")
        private const val serialVersionUID = 2290147653386917520L
    }
}
