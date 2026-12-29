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

package com.onlinepayments.sdk.client.android.infrastructure.helpers

import com.onlinepayments.sdk.client.android.domain.exceptions.ConfigurationException
import com.onlinepayments.sdk.client.android.infrastructure.utils.AmountFormatter
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AmountFormatterTest {

    @Test
    fun `formatAmountInMajorUnits formats a zero-decimal currency (JPY) without a decimal point`() {
        assertEquals("1000", AmountFormatter.formatAmountInMajorUnits(1000L, "JPY"))
    }

    @Test
    fun `formatAmountInMajorUnits formats a two-decimal currency (EUR)`() {
        assertEquals("10.00", AmountFormatter.formatAmountInMajorUnits(1000L, "EUR"))
    }

    @Test
    fun `formatAmountInMajorUnits formats a two-decimal currency with fractional cents (USD)`() {
        assertEquals("25.50", AmountFormatter.formatAmountInMajorUnits(2550L, "USD"))
    }

    @Test
    fun `formatAmountInMajorUnits formats a three-decimal currency (BHD)`() {
        assertEquals("1.000", AmountFormatter.formatAmountInMajorUnits(1000L, "BHD"))
    }

    @Test
    fun `formatAmountInMajorUnits formats a four-decimal currency (CLF)`() {
        assertEquals("1.2345", AmountFormatter.formatAmountInMajorUnits(12345L, "CLF"))
    }

    @Test
    fun `formatAmountInMajorUnits zero-pads an amount smaller than the currency exponent`() {
        assertEquals("0.05", AmountFormatter.formatAmountInMajorUnits(5L, "EUR"))
    }

    @Test
    fun `formatAmountInMajorUnits formats a zero amount`() {
        assertEquals("0.00", AmountFormatter.formatAmountInMajorUnits(0L, "EUR"))
        assertEquals("0", AmountFormatter.formatAmountInMajorUnits(0L, "JPY"))
    }

    @Test
    fun `formatAmountInMajorUnits uses a decimal point independent of the default locale`() {
        val defaultLocale = Locale.getDefault()

        try {
            Locale.setDefault(Locale.GERMANY)

            assertEquals("25.50", AmountFormatter.formatAmountInMajorUnits(2550L, "EUR"))
        } finally {
            Locale.setDefault(defaultLocale)
        }
    }

    @Test
    fun `formatAmountInMajorUnits throws ConfigurationException for a negative amount`() {
        val exception = assertFailsWith<ConfigurationException> {
            AmountFormatter.formatAmountInMajorUnits(-1L, "EUR")
        }

        assertEquals("Transaction amount must be a non-negative integer.", exception.message)
    }

    @Test
    fun `formatAmountInMajorUnits throws ConfigurationException for a malformed currency code`() {
        listOf("NOT_A_CURRENCY", "jpy").forEach { currencyCode ->
            val exception = assertFailsWith<ConfigurationException> {
                AmountFormatter.formatAmountInMajorUnits(1000L, currencyCode)
            }

            assertEquals("Malformed currency code: $currencyCode.", exception.message)
        }
    }
}
