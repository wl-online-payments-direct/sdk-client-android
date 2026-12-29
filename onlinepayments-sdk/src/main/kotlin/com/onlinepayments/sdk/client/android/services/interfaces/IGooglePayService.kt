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

package com.onlinepayments.sdk.client.android.services.interfaces

import com.google.android.gms.tasks.Task
import com.google.android.gms.wallet.PaymentData
import com.onlinepayments.sdk.client.android.domain.PaymentContextWithAmount
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayConfig
import com.onlinepayments.sdk.client.android.domain.paymentProduct.specificData.PaymentProduct320SpecificData
import com.onlinepayments.sdk.client.android.facade.listeners.GooglePayPaymentSheetCallbacks

internal interface IGooglePayService {
    suspend fun isReadyToPay(specificData: PaymentProduct320SpecificData?): Boolean

    suspend fun isReady(
        specificData: PaymentProduct320SpecificData?,
        paymentContext: PaymentContextWithAmount,
        config: GooglePayConfig,
        callbacks: GooglePayPaymentSheetCallbacks?,
    ): Boolean

    suspend fun getAllowedPaymentMethods(
        specificData: PaymentProduct320SpecificData?,
        paymentContext: PaymentContextWithAmount,
        config: GooglePayConfig,
        callbacks: GooglePayPaymentSheetCallbacks?,
    ): String

    suspend fun loadPaymentData(
        specificData: PaymentProduct320SpecificData?,
        paymentContext: PaymentContextWithAmount,
        config: GooglePayConfig,
        callbacks: GooglePayPaymentSheetCallbacks?,
    ): Task<PaymentData>
}
