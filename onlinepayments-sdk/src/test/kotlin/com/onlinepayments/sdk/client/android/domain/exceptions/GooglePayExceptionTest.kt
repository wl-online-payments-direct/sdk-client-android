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

package com.onlinepayments.sdk.client.android.domain.exceptions

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class GooglePayExceptionTest {

    @Test
    fun `sets the message and the code to GOOGLE_PAY_EXCEPTION`() {
        val exception = GooglePayException("This merchant is not enabled for Google Pay.")

        assertEquals("This merchant is not enabled for Google Pay.", exception.message)
        assertEquals(SdkExceptionType.GOOGLE_PAY_EXCEPTION, exception.code)
    }

    @Test
    fun `leaves the metadata null when not provided`() {
        val exception = GooglePayException("This merchant is not enabled for Google Pay.")

        assertNull(exception.metadata)
    }

    @Test
    fun `carries the provided metadata`() {
        val exception = GooglePayException(
            "This merchant is not enabled for Google Pay.",
            mapOf("reason" to "MERCHANT_ACCOUNT_ERROR"),
        )

        assertEquals(mapOf("reason" to "MERCHANT_ACCOUNT_ERROR"), exception.metadata)
    }

    @Test
    fun `is an SdkException and an Exception`() {
        val exception: Any = GooglePayException("This merchant is not enabled for Google Pay.")

        assertIs<SdkException>(exception)
        assertIs<Exception>(exception)
    }
}
