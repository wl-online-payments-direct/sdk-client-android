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
 * Restrictions on the cards the customer can select in the Google Pay payment sheet.
 *
 * @param allowsCredit `false` excludes credit cards; credit cards are allowed when not set
 * @param allowsPrepaid `false` excludes prepaid cards; prepaid cards are allowed when not set
 * @param allowedIssuerCountryCodes the ISO 3166-1 alpha-2 country codes of the card issuers that are allowed; cannot
 * be combined with blockedIssuerCountryCodes
 * @param blockedIssuerCountryCodes the ISO 3166-1 alpha-2 country codes of the card issuers that are not allowed;
 * cannot be combined with allowedIssuerCountryCodes
 */
data class GooglePayCardOptions @JvmOverloads constructor(
    var allowsCredit: Boolean? = null,
    var allowsPrepaid: Boolean? = null,
    var allowedIssuerCountryCodes: List<String>? = null,
    var blockedIssuerCountryCodes: List<String>? = null,
) : Serializable {

    companion object {
        @Suppress("Unused")
        private const val serialVersionUID = -2817465093821744561L
    }
}
