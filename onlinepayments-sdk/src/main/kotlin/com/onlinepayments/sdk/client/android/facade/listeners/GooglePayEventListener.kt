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

import com.onlinepayments.sdk.client.android.domain.exceptions.GooglePayException
import com.onlinepayments.sdk.client.android.domain.exceptions.SdkException
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayPaymentResult

/**
 * Callback Interface that is invoked when a Google Pay payment completes. The methods are invoked on the main thread.
 */
interface GooglePayEventListener {

    /**
     * Invoked when the payment succeeded.
     *
     * @param result the payment token and the customer data that was requested
     */
    fun onPaymentSuccess(result: GooglePayPaymentResult)

    /**
     * Invoked when the customer closed the payment sheet. This is not an error. Reset any UI state you changed when
     * the payment started.
     */
    fun onPaymentCancel() {
        // Optional: closing the payment sheet needs no action by default.
    }

    /**
     * Invoked when the payment failed.
     *
     * @param exception a [GooglePayException] when Google returned an error, otherwise another [SdkException]
     */
    fun onPaymentError(exception: SdkException)
}
