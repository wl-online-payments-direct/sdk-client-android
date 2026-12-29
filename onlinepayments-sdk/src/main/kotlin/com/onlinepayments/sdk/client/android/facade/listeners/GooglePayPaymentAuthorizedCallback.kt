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

import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayAuthorizationResult
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayPaymentResult

/**
 * Callback Interface that is invoked when the customer confirms the payment in the Google Pay payment sheet. The
 * method is invoked on the main thread.
 */
fun interface GooglePayPaymentAuthorizedCallback {

    /**
     * Invoked when the customer confirms the payment. Process the payment, for example with Create Payment on your
     * server. The payment sheet stays open until the answer is completed.
     *
     * @param payment the payment token and the customer data that was requested
     * @param completion receives [GooglePayAuthorizationResult.success] or [GooglePayAuthorizationResult.failure]
     */
    fun onPaymentAuthorized(
        payment: GooglePayPaymentResult,
        completion: GooglePayCompletion<GooglePayAuthorizationResult>
    )
}
