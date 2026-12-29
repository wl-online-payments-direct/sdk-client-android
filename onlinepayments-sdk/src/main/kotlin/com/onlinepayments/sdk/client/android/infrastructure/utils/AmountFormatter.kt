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

package com.onlinepayments.sdk.client.android.infrastructure.utils

import com.onlinepayments.sdk.client.android.domain.exceptions.ConfigurationException
import java.math.BigDecimal

internal object AmountFormatter {
    private val currenciesWithNoDecimals = setOf(
        "BIF",
        "CLP",
        "DJF",
        "GNF",
        "ISK",
        "JPY",
        "KMF",
        "KRW",
        "PYG",
        "RWF",
        "UGX",
        "UYI",
        "VND",
        "VUV",
        "XAF",
        "XOF",
        "XPF",
    )

    private val currenciesWithThreeDecimals = setOf("BHD", "IQD", "JOD", "KWD", "LYD", "OMR", "TND")

    private val currenciesWithFourDecimals = setOf("CLF", "UYW")

    private val currencyCodePattern = Regex("^[A-Z]{3}$")

    /**
     * Formats an amount in the smallest possible denominator of the currency as a decimal string in the major unit,
     * for example 1298 EUR as "12.98", with the number of decimals of ISO 4217 and independent of the locale.
     */
    fun formatAmountInMajorUnits(amount: Long, currencyCode: String): String {
        if (amount < 0) {
            throw ConfigurationException("Transaction amount must be a non-negative integer.")
        }

        if (!currencyCodePattern.matches(currencyCode)) {
            throw ConfigurationException("Malformed currency code: $currencyCode.")
        }

        return BigDecimal.valueOf(amount, getFractionDigits(currencyCode)).toPlainString()
    }

    /**
     * Returns the number of decimals of the currency according to ISO 4217.
     */
    fun getFractionDigits(currencyCode: String): Int {
        return when (currencyCode) {
            in currenciesWithNoDecimals -> 0
            in currenciesWithThreeDecimals -> 3
            in currenciesWithFourDecimals -> 4
            else -> 2
        }
    }
}
