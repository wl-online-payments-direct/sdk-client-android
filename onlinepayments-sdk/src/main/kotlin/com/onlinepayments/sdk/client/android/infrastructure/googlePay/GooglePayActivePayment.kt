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

package com.onlinepayments.sdk.client.android.infrastructure.googlePay

import com.onlinepayments.sdk.client.android.domain.PaymentContextWithAmount
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayConfig
import com.onlinepayments.sdk.client.android.facade.listeners.GooglePayPaymentSheetCallbacks

/**
 * The payment that is open in the Google Pay payment sheet, from the launch until the result. The callbacks belong to
 * the component that opened the sheet: after a configuration change the new component takes them over.
 */
internal class GooglePayActivePayment(
    val paymentContext: PaymentContextWithAmount,
    val config: GooglePayConfig,
    val callbackIntents: List<String>,
    transactionState: GooglePayTransactionState,
    callbacks: GooglePayPaymentSheetCallbacks? = null,
) {
    @Volatile
    var transactionState: GooglePayTransactionState = transactionState

    @Volatile
    var callbacks: GooglePayPaymentSheetCallbacks? = callbacks
}
