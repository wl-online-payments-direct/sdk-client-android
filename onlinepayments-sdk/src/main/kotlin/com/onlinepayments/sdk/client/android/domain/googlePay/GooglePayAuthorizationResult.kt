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
 * Answer to a payment authorization in the Google Pay payment sheet. Create it with [success] or [failure].
 */
class GooglePayAuthorizationResult private constructor(
    val success: Boolean,
    val message: String?,
    val reason: GooglePaySheetErrorReason?,
) : Serializable {

    companion object {
        @Suppress("Unused")
        private const val serialVersionUID = -1730582946613072958L

        /**
         * The payment is authorized and the payment sheet closes.
         */
        @JvmStatic
        fun success(): GooglePayAuthorizationResult = GooglePayAuthorizationResult(true, null, null)

        /**
         * The payment is not authorized. The payment sheet stays open and shows the message.
         *
         * @param message the text shown to the customer
         * @param reason the kind of error, [GooglePaySheetErrorReason.OTHER_ERROR] when not set
         */
        @JvmStatic
        @JvmOverloads
        fun failure(message: String, reason: GooglePaySheetErrorReason? = null): GooglePayAuthorizationResult =
            GooglePayAuthorizationResult(false, message, reason)
    }
}
