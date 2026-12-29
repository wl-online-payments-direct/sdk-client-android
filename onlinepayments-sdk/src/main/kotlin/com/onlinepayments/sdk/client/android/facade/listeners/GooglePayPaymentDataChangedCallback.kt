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

package com.onlinepayments.sdk.client.android.facade.listeners

import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayPaymentDataChange
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayPaymentDataUpdate

/**
 * Callback Interface that is invoked when the customer changes the shipping address, the shipping option or the card
 * in the Google Pay payment sheet. The method is invoked on the main thread.
 */
fun interface GooglePayPaymentDataChangedCallback {

    /**
     * Invoked when the payment sheet opens and when the customer changes the payment data.
     *
     * @param change what the customer selected
     * @param completion receives the new total, display items and shipping options, or an error shown in the payment
     * sheet. Values that are not set stay unchanged
     */
    fun onPaymentDataChanged(
        change: GooglePayPaymentDataChange,
        completion: GooglePayCompletion<GooglePayPaymentDataUpdate>
    )
}
