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
 * Shipping address request of the Google Pay payment sheet.
 *
 * @param allowedCountryCodes the ISO 3166-1 alpha-2 country codes the shipping address can be in; all countries when
 * not set
 * @param phoneNumberRequired when `true`, a phone number is requested with the shipping address
 * @param options the shipping options shown in the Google Pay payment sheet; they require payment data callbacks
 * @param defaultSelectedOptionId the id of the shipping option that is selected when the payment sheet opens
 */
data class GooglePayShippingConfig @JvmOverloads constructor(
    var allowedCountryCodes: List<String>? = null,
    var phoneNumberRequired: Boolean? = null,
    var options: List<GooglePayShippingOption>? = null,
    var defaultSelectedOptionId: String? = null,
) : Serializable {

    companion object {
        @Suppress("Unused")
        private const val serialVersionUID = 7350196482913570824L
    }
}
