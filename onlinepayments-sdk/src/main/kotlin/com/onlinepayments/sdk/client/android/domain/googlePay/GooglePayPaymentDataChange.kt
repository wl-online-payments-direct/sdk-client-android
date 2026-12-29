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
 * A change in the Google Pay payment sheet, passed to payment data callbacks.
 *
 * @param callbackTrigger what changed
 * @param shippingAddress the selected shipping address, when it was requested
 * @param shippingOptionId the id of the selected shipping option, when shipping options are shown
 * @param card the selected card
 */
@ConsistentCopyVisibility
data class GooglePayPaymentDataChange internal constructor(
    val callbackTrigger: GooglePayCallbackTrigger,
    val shippingAddress: GooglePayPartialAddress?,
    val shippingOptionId: String?,
    val card: GooglePayCardInfo?,
) : Serializable {

    companion object {
        @Suppress("Unused")
        private const val serialVersionUID = 6402813597184620738L
    }
}
