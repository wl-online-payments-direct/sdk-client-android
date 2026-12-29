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

import android.content.Context
import com.google.android.gms.tasks.Task
import com.google.android.gms.wallet.IsReadyToPayRequest
import com.google.android.gms.wallet.PaymentData
import com.google.android.gms.wallet.PaymentDataRequest
import com.google.android.gms.wallet.PaymentsClient
import com.google.android.gms.wallet.Wallet
import com.google.android.gms.wallet.WalletConstants
import com.onlinepayments.sdk.client.android.infrastructure.interfaces.IGooglePayClient
import kotlinx.coroutines.tasks.await
import org.json.JSONObject

internal class GooglePayClient(
    private val context: Context,
    private val isProduction: Boolean,
) : IGooglePayClient {

    private val paymentsClient: PaymentsClient by lazy {
        val environment = if (isProduction) WalletConstants.ENVIRONMENT_PRODUCTION else WalletConstants.ENVIRONMENT_TEST

        Wallet.getPaymentsClient(context, Wallet.WalletOptions.Builder().setEnvironment(environment).build())
    }

    override suspend fun isReadyToPay(request: JSONObject): Boolean {
        return paymentsClient.isReadyToPay(IsReadyToPayRequest.fromJson(request.toString())).await()
    }

    override fun loadPaymentData(request: JSONObject): Task<PaymentData> {
        return paymentsClient.loadPaymentData(PaymentDataRequest.fromJson(request.toString()))
    }
}
