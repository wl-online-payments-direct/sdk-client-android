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
 * A shipping option shown in the Google Pay payment sheet.
 *
 * @param id the identifier of the shipping option, returned in the payment result
 * @param label the name of the shipping option shown to the customer
 * @param description an additional description shown to the customer
 */
data class GooglePayShippingOption @JvmOverloads constructor(
    val id: String,
    val label: String,
    var description: String? = null,
) : Serializable {

    companion object {
        @Suppress("Unused")
        private const val serialVersionUID = -6093418257730162945L
    }
}
