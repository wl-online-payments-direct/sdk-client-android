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

package com.onlinepayments.sdk.client.android.domain.exceptions

class GooglePayException @JvmOverloads constructor(
    message: String,
    metadata: SdkExceptionMetadata? = null,
    cause: Throwable? = null
) : SdkException(
    message = message,
    code = SdkExceptionType.GOOGLE_PAY_EXCEPTION,
    metadata = metadata,
    cause = cause
) {
    val reason: String?
        get() = metadata?.get(REASON_KEY) as? String

    companion object {
        /** The key of the reason in the metadata. */
        const val REASON_KEY = "reason"

        /** Google Pay cannot be used by this customer on this device, or is not set up for the merchant. */
        const val REASON_NOT_AVAILABLE = "NOT_AVAILABLE"

        /** Google Pay did not answer the availability check in time. */
        const val REASON_TIMEOUT = "TIMEOUT"

        /** The availability check failed for another reason than an answer of Google Pay. See the cause. */
        const val REASON_AVAILABILITY_CHECK_FAILED = "AVAILABILITY_CHECK_FAILED"

        @Suppress("Unused")
        private const val serialVersionUID = 8462750193846502929L
    }
}
