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

import com.onlinepayments.sdk.client.android.domain.AmountOfMoneyWithAmount
import com.onlinepayments.sdk.client.android.domain.PaymentContextWithAmount
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayConfig
import com.onlinepayments.sdk.client.android.domain.googlePay.GooglePayTotalStatus
import com.onlinepayments.sdk.client.android.facade.listeners.GooglePayPaymentSheetCallbacks
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.assertEquals
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertSame

class GooglePayPaymentRegistryTest {
    @AfterTest
    fun tearDown() {
        GooglePayPaymentRegistry.endPayment(null)
    }

    @Test
    fun `awaitCallbacks returns the callbacks of the payment`() = runTest {
        val callbacks = GooglePayPaymentSheetCallbacks()
        val payment = createActivePayment(callbacks)

        assertSame(callbacks, GooglePayPaymentRegistry.awaitCallbacks(payment))
    }

    @Test
    fun `endPayment ends only the given payment, or the active payment without one`() {
        val firstPayment = createActivePayment()
        val secondPayment = createActivePayment()

        GooglePayPaymentRegistry.startPayment(secondPayment)
        GooglePayPaymentRegistry.endPayment(firstPayment)

        assertSame(secondPayment, GooglePayPaymentRegistry.getActivePayment())

        GooglePayPaymentRegistry.endPayment(null)

        assertNull(GooglePayPaymentRegistry.getActivePayment())
    }

    @Test
    fun `acquireSlot gives each component of a scope its own slot and reuses a released slot`() {
        val scope = Any()
        val otherScope = Any()

        assertEquals(0, GooglePayPaymentRegistry.acquireSlot(scope))
        assertEquals(1, GooglePayPaymentRegistry.acquireSlot(scope))
        assertEquals(0, GooglePayPaymentRegistry.acquireSlot(otherScope))

        GooglePayPaymentRegistry.releaseSlot(scope, 0)

        assertEquals(0, GooglePayPaymentRegistry.acquireSlot(scope))
        assertEquals(2, GooglePayPaymentRegistry.acquireSlot(scope))
    }

    private fun createActivePayment(callbacks: GooglePayPaymentSheetCallbacks? = null) = GooglePayActivePayment(
        paymentContext = PaymentContextWithAmount(AmountOfMoneyWithAmount(1057L, "EUR"), "NL"),
        config = GooglePayConfig("TestPSPID", "Test Merchant"),
        callbackIntents = emptyList(),
        transactionState = GooglePayTransactionState(1057L, GooglePayTotalStatus.FINAL, emptyList()),
        callbacks = callbacks,
    )
}
