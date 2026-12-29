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
 * An error shown to the customer in the Google Pay payment sheet.
 *
 * @param reason the kind of error
 * @param message the text shown to the customer
 */
data class GooglePaySheetError(
    val reason: GooglePaySheetErrorReason,
    val message: String,
) : Serializable {

    companion object {
        @Suppress("Unused")
        private const val serialVersionUID = 5517390824061937412L
    }
}
