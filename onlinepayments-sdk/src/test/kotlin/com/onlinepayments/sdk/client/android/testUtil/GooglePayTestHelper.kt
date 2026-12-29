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

package com.onlinepayments.sdk.client.android.testUtil

import android.content.Context
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wallet.PaymentsClient
import com.google.android.gms.wallet.Wallet
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic

/**
 * Replaces the Google Pay client for all threads, so that tests do not need Google Play services.
 */
object GooglePayTestHelper {

    @JvmStatic
    fun mockGooglePay(isReadyToPay: Boolean) {
        val paymentsClient = mockk<PaymentsClient>()
        every { paymentsClient.isReadyToPay(any()) } returns Tasks.forResult(isReadyToPay)

        mockkStatic(Wallet::class)
        every { Wallet.getPaymentsClient(any<Context>(), any()) } returns paymentsClient
    }

    @JvmStatic
    fun unmockGooglePay() {
        unmockkStatic(Wallet::class)
    }
}
