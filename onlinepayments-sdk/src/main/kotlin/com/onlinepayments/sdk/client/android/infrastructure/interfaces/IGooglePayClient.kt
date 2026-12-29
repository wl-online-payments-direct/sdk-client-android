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

package com.onlinepayments.sdk.client.android.infrastructure.interfaces

import com.google.android.gms.tasks.Task
import com.google.android.gms.wallet.PaymentData
import org.json.JSONObject

internal interface IGooglePayClient {
    suspend fun isReadyToPay(request: JSONObject): Boolean

    fun loadPaymentData(request: JSONObject): Task<PaymentData>
}
