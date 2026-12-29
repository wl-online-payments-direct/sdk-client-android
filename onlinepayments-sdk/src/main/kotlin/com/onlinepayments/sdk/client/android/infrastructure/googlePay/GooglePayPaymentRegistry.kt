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

import com.onlinepayments.sdk.client.android.facade.listeners.GooglePayPaymentSheetCallbacks
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import java.util.WeakHashMap

/**
 * Keeps the open payment in memory, because Google creates a new callback instance for every call. Only one payment
 * sheet is open at a time, so there is one open payment, which the components share.
 *
 * Also hands out the slots that make the keys of the components unique: the components of one Activity, and the
 * Fragments of that Activity, share the result registry of the Activity.
 */
internal object GooglePayPaymentRegistry {
    private const val CALLBACKS_WAIT_TIME_IN_MILLISECONDS = 2000L
    private const val CALLBACKS_POLL_INTERVAL_IN_MILLISECONDS = 5L

    private var activePayment: GooglePayActivePayment? = null
    private val usedSlots = WeakHashMap<Any, MutableSet<Int>>()

    /**
     * Returns the lowest slot that no other component of the same [scope] uses. A recreated Activity starts without
     * components, so its components get the same slots again when they are created in the same order.
     */
    @Synchronized
    fun acquireSlot(scope: Any): Int {
        val slots = usedSlots.getOrPut(scope) { mutableSetOf() }
        val slot = generateSequence(0) { it + 1 }.first { it !in slots }

        slots.add(slot)

        return slot
    }

    @Synchronized
    fun releaseSlot(scope: Any, slot: Int) {
        usedSlots[scope]?.remove(slot)
    }

    @Synchronized
    fun startPayment(payment: GooglePayActivePayment) {
        activePayment = payment
    }

    /**
     * Ends the given payment, or the active payment when [payment] is `null`.
     */
    @Synchronized
    fun endPayment(payment: GooglePayActivePayment?) {
        if (payment == null || activePayment === payment) {
            activePayment = null
        }
    }

    @Synchronized
    fun getActivePayment(): GooglePayActivePayment? = activePayment

    /**
     * Returns the callbacks of the payment. When Google calls during a configuration change, waits shortly until the
     * new component takes them over.
     */
    suspend fun awaitCallbacks(payment: GooglePayActivePayment): GooglePayPaymentSheetCallbacks? {
        payment.callbacks?.let { return it }

        return withTimeoutOrNull(CALLBACKS_WAIT_TIME_IN_MILLISECONDS) {
            var callbacks = payment.callbacks

            while (callbacks == null) {
                delay(CALLBACKS_POLL_INTERVAL_IN_MILLISECONDS)
                callbacks = payment.callbacks
            }

            callbacks
        }
    }
}
