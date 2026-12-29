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
 * Billing address request of the Google Pay payment sheet.
 *
 * @param format the format of the billing address, [GooglePayAddressFormat.MIN] (name, country code and postal code)
 * when not set
 * @param phoneNumberRequired when `true`, a phone number is requested with the billing address
 */
data class GooglePayBillingAddressConfig @JvmOverloads constructor(
    var format: GooglePayAddressFormat? = null,
    var phoneNumberRequired: Boolean? = null,
) : Serializable {

    companion object {
        @Suppress("Unused")
        private const val serialVersionUID = 1958204736152840731L
    }
}
