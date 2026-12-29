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
 * An item shown in the Google Pay payment sheet, in the currency of the payment context.
 *
 * @param label the text shown to the customer
 * @param type the kind of item
 * @param amount the amount in the smallest possible denominator of the currency; negative only for
 * [GooglePayDisplayItemType.DISCOUNT]
 * @param status whether the amount is final or pending; final when not set
 */
data class GooglePayDisplayItem @JvmOverloads constructor(
    val label: String,
    val type: GooglePayDisplayItemType,
    val amount: Long,
    var status: GooglePayDisplayItemStatus? = null,
) : Serializable {

    companion object {
        @Suppress("Unused")
        private const val serialVersionUID = -4471039265818203576L
    }
}
