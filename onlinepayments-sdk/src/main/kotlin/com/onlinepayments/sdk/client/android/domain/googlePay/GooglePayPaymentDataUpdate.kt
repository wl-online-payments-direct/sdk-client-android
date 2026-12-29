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
 * Answer to a change in the Google Pay payment sheet. Values that are not set are not changed.
 *
 * @param total the new total amount in the smallest possible denominator of the currency
 * @param totalStatus whether the new total amount is final or estimated
 * @param displayItems the new items shown in the payment sheet
 * @param shippingOptions the new shipping options shown in the payment sheet
 * @param error the error shown to the customer in the payment sheet
 */
data class GooglePayPaymentDataUpdate @JvmOverloads constructor(
    var total: Long? = null,
    var totalStatus: GooglePayTotalStatus? = null,
    var displayItems: List<GooglePayDisplayItem>? = null,
    var shippingOptions: List<GooglePayShippingOption>? = null,
    var error: GooglePaySheetError? = null,
) : Serializable {

    companion object {
        @Suppress("Unused")
        private const val serialVersionUID = -8625037419153862204L
    }
}
