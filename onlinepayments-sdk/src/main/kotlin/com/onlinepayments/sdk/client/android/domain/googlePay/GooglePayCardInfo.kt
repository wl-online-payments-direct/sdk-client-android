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
 * The card selected in the Google Pay payment sheet, passed to payment data callbacks.
 *
 * @param network the card network, for example "VISA"; do not show it to the customer
 * @param fundingSource the funding source of the card
 * @param billingAddress the partial billing address of the card, when it was requested
 */
@ConsistentCopyVisibility
data class GooglePayCardInfo internal constructor(
    val network: String?,
    val fundingSource: GooglePayCardFundingSource,
    val billingAddress: GooglePayPartialAddress?,
) : Serializable {

    companion object {
        @Suppress("Unused")
        private const val serialVersionUID = -3901274658822416093L
    }
}
