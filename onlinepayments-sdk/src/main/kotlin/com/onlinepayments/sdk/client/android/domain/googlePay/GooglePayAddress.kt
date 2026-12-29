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
 * An address returned by Google Pay.
 *
 * @param name the name of the recipient
 * @param address1 the first line of the address
 * @param address2 the second line of the address
 * @param address3 the third line of the address
 * @param locality the city or town
 * @param administrativeArea the country subdivision, such as a state or province
 * @param postalCode the postal code
 * @param countryCode the ISO 3166-1 alpha-2 country code
 * @param phoneNumber the phone number, when it was requested
 */
@ConsistentCopyVisibility
data class GooglePayAddress internal constructor(
    val name: String?,
    val address1: String?,
    val address2: String?,
    val address3: String?,
    val locality: String?,
    val administrativeArea: String?,
    val postalCode: String?,
    val countryCode: String?,
    val phoneNumber: String?,
) : Serializable {

    /**
     * Returns the text of the address with the personal data masked. The locality, the administrative area and the
     * country code stay visible.
     */
    override fun toString(): String {
        return "GooglePayAddress(" +
            "name=${PersonalDataMasker.maskPersonalData(name)}, " +
            "address1=${PersonalDataMasker.maskPersonalData(address1)}, " +
            "address2=${PersonalDataMasker.maskPersonalData(address2)}, " +
            "address3=${PersonalDataMasker.maskPersonalData(address3)}, " +
            "locality=$locality, " +
            "administrativeArea=$administrativeArea, " +
            "postalCode=${PersonalDataMasker.maskPersonalData(postalCode)}, " +
            "countryCode=$countryCode, " +
            "phoneNumber=${PersonalDataMasker.maskPersonalData(phoneNumber)})"
    }

    companion object {
        @Suppress("Unused")
        private const val serialVersionUID = -5149307628840193356L
    }
}
