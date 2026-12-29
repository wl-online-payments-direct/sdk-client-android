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

/**
 * Callback Interface that returns the answer of a Google Pay payment sheet callback. Call [complete] once, from any
 * thread. When the answer does not arrive in the time Google allows, Google shows a timeout error in the payment
 * sheet.
 *
 * @param T the type of the answer
 */
fun interface GooglePayCompletion<T> {

    /**
     * Sends the answer to the Google Pay payment sheet. Only the first call is used.
     *
     * @param result the answer of the callback
     */
    fun complete(result: T)
}
