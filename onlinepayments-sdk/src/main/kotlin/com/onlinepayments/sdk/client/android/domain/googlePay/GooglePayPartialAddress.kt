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

import com.onlinepayments.sdk.client.android.infrastructure.utils.PersonalDataMasker
import java.io.Serializable

/**
 * A partial address passed to payment data callbacks. It has no name and no street until the payment is authorized.
 *
 * @param locality the city or town
 * @param administrativeArea the country subdivision, such as a state or province
 * @param postalCode the postal code
 * @param countryCode the ISO 3166-1 alpha-2 country code
 */
@ConsistentCopyVisibility
data class GooglePayPartialAddress internal constructor(
    val locality: String?,
    val administrativeArea: String?,
    val postalCode: String?,
    val countryCode: String?,
) : Serializable {

    /**
     * Returns the text of the address with the postal code masked.
     */
    override fun toString(): String {
        return "GooglePayPartialAddress(" +
            "locality=$locality, " +
            "administrativeArea=$administrativeArea, " +
            "postalCode=${PersonalDataMasker.maskPersonalData(postalCode)}, " +
            "countryCode=$countryCode)"
    }

    companion object {
        @Suppress("Unused")
        private const val serialVersionUID = 8813560427195031674L
    }
}
