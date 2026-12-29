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

import java.io.Serializable

/**
 * Configuration of the Google Pay component.
 *
 * @param pspid your PSPID on the platform, the same one your server uses for Create Payment. It is not the Google
 * merchant id
 * @param merchantName the merchant name shown in the Google Pay payment sheet
 * @param acquirerCountryCode the ISO 3166-1 alpha-2 country code of your acquiring bank, when it differs from the
 * country code of the payment context
 * @param checkoutOption the text of the main button in the Google Pay payment sheet
 * @param cards the restrictions on the cards the customer can select
 * @param emailRequired when `true`, the customer's email address is returned in the payment result
 * @param shipping when set, the shipping address is requested and returned in the payment result
 * @param billingAddress when set, the billing address of the selected card is requested and returned in the payment
 * result
 * @param displayItems the items shown in the Google Pay payment sheet
 * @param totalLabel the label of the total amount in the Google Pay payment sheet, required when display items are set
 * @param totalStatus whether the total amount is final or estimated
 * @param button the appearance of the Google Pay button; Google defaults are used when it is not set
 */
data class GooglePayConfig @JvmOverloads constructor(
    val pspid: String,
    val merchantName: String,
    var acquirerCountryCode: String? = null,
    var checkoutOption: GooglePayCheckoutOption? = null,
    var cards: GooglePayCardOptions? = null,
    var emailRequired: Boolean? = null,
    var shipping: GooglePayShippingConfig? = null,
    var billingAddress: GooglePayBillingAddressConfig? = null,
    var displayItems: List<GooglePayDisplayItem>? = null,
    var totalLabel: String? = null,
    var totalStatus: GooglePayTotalStatus? = null,
    var button: GooglePayButtonOptions? = null,
) : Serializable {

    companion object {
        @Suppress("Unused")
        private const val serialVersionUID = 4602781935067218347L
    }
}
